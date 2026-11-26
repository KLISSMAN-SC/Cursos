import {
  CanActivate,
  ExecutionContext,
  Injectable,
  OnModuleInit,
  UnauthorizedException,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { createHmac, timingSafeEqual } from 'node:crypto';
import type { Request } from 'express';

export interface UsuarioAutenticado {
  id: string;
  roles: string[];
}

export type RequestAutenticada = Request & { usuario: UsuarioAutenticado };

@Injectable()
export class AuthGuard implements CanActivate, OnModuleInit {
  constructor(private readonly config: ConfigService) {}

  onModuleInit(): void {
    if (!this.config.get<string>('JWT_SECRET')) {
      throw new Error('JWT_SECRET es obligatorio para iniciar ProgresoService.');
    }
  }

  canActivate(context: ExecutionContext): boolean {
    const request = context.switchToHttp().getRequest<RequestAutenticada>();
    const token = request.headers.authorization?.match(/^Bearer\s+(.+)$/i)?.[1];
    const secret = this.config.get<string>('JWT_SECRET');
    if (!token || !secret) throw new UnauthorizedException('Se requiere una sesión válida.');

    const parts = token.split('.');
    if (parts.length !== 3) throw new UnauthorizedException('Token inválido.');
    try {
      const header = JSON.parse(Buffer.from(parts[0], 'base64url').toString('utf8'));
      const claims = JSON.parse(Buffer.from(parts[1], 'base64url').toString('utf8'));
      if (header.alg !== 'HS256' || typeof claims.sub !== 'string' || !claims.sub) {
        throw new Error('Claims inválidos');
      }

      const expected = createHmac('sha256', secret)
        .update(`${parts[0]}.${parts[1]}`)
        .digest();
      const actual = Buffer.from(parts[2], 'base64url');
      if (actual.length !== expected.length || !timingSafeEqual(actual, expected)) {
        throw new Error('Firma inválida');
      }

      const now = Math.floor(Date.now() / 1000);
      if (typeof claims.exp !== 'number' || claims.exp <= now) throw new Error('Token expirado');
      if (typeof claims.nbf === 'number' && claims.nbf > now) throw new Error('Token aún no válido');
      const issuer = this.config.get<string>('JWT_ISSUER');
      if (issuer && claims.iss !== issuer) throw new Error('Emisor inválido');

      request.usuario = {
        id: claims.sub,
        roles: Array.isArray(claims.roles)
          ? claims.roles.filter((role: unknown): role is string => typeof role === 'string')
          : typeof claims.rol === 'string'
            ? [claims.rol]
            : [],
      };
      return true;
    } catch {
      throw new UnauthorizedException('Token inválido o expirado.');
    }
  }
}
