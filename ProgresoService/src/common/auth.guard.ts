import {
  CanActivate,
  ExecutionContext,
  Injectable,
  ServiceUnavailableException,
  UnauthorizedException,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { createRemoteJWKSet, errors, jwtVerify } from 'jose';
import type { Request } from 'express';

export interface UsuarioAutenticado {
  id: string;
  roles: string[];
}

export type RequestAutenticada = Request & { usuario: UsuarioAutenticado };

@Injectable()
export class AuthGuard implements CanActivate {
  private readonly jwks: ReturnType<typeof createRemoteJWKSet>;
  private readonly issuer: string;
  private readonly audience: string;

  constructor(config: ConfigService) {
    const jwksUrl = config.get<string>('JWT_JWKS_URL', 'http://localhost:8081/oauth2/jwks');
    this.issuer = config.get<string>('JWT_ISSUER', 'http://localhost:8081');
    this.audience = config.get<string>('JWT_AUDIENCE', 'aulabreve-api');
    this.jwks = createRemoteJWKSet(new URL(jwksUrl), {
      timeoutDuration: 5000,
      cooldownDuration: 30_000,
      cacheMaxAge: 600_000,
    });
  }

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const request = context.switchToHttp().getRequest<RequestAutenticada>();
    const token = request.headers.authorization?.match(/^Bearer\s+(.+)$/i)?.[1];
    if (!token) throw new UnauthorizedException('Se requiere una sesión válida.');

    try {
      const { payload } = await jwtVerify(token, this.jwks, {
        algorithms: ['RS256'],
        issuer: this.issuer,
        audience: this.audience,
        requiredClaims: ['sub', 'exp'],
        clockTolerance: 5,
      });

      if (
        typeof payload.sub !== 'string' ||
        !/^[0-9]+$/.test(payload.sub) ||
        !Number.isSafeInteger(Number(payload.sub)) ||
        Number(payload.sub) <= 0
      ) {
        throw new UnauthorizedException('El token no contiene un usuario válido.');
      }

      request.usuario = {
        id: payload.sub,
        roles: Array.isArray(payload.roles)
          ? payload.roles.filter((role): role is string => typeof role === 'string')
          : [],
      };
      return true;
    } catch (error) {
      if (error instanceof UnauthorizedException) throw error;
      if (error instanceof errors.JOSEError) {
        if (
          error.code === 'ERR_JOSE_GENERIC' ||
          error.code === 'ERR_JWKS_INVALID' ||
          error.code === 'ERR_JWKS_TIMEOUT'
        ) {
          throw new ServiceUnavailableException(
            'No se pudieron consultar las claves públicas de UsuarioService.',
          );
        }
        throw new UnauthorizedException('El token es inválido o expiró.');
      }
      throw new ServiceUnavailableException(
        'No se pudo validar el token con UsuarioService.',
      );
    }
  }
}
