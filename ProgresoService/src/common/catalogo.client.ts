import {
  ForbiddenException,
  Injectable,
  ServiceUnavailableException,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { env } from '../config/env';

export interface LeccionCatalogo {
  id: string;
  titulo: string;
  orden?: number;
}

export interface ModuloCatalogo {
  id: string;
  titulo: string;
  orden?: number;
  lecciones: LeccionCatalogo[];
}

export interface CursoAutorizado {
  autorizado: true;
  cursoId: string;
  titulo: string;
  modulos: ModuloCatalogo[];
}

@Injectable()
export class CatalogoClient {
  constructor(private readonly config: ConfigService) {}

  async obtenerCursoAutorizado(
    usuarioId: string,
    cursoId: string,
    token: string,
    leccionId?: string,
  ): Promise<CursoAutorizado> {
    const baseUrl = this.config.get<string>('CATALOG_SERVICE_URL', env.catalogUrl);
    if (!baseUrl) {
      throw new ServiceUnavailableException('La integración con CatalogoService no está configurada.');
    }

    const path = this.config.get<string>(
      'CATALOG_PROGRESS_AUTH_PATH',
      env.catalogAuthorizationPath,
    );
    let response: Response;
    try {
      response = await fetch(new URL(path, baseUrl), {
        method: 'POST',
        headers: {
          authorization: `Bearer ${token}`,
          'content-type': 'application/json',
          accept: 'application/json',
        },
        body: JSON.stringify({ usuarioId, cursoId, ...(leccionId ? { leccionId } : {}) }),
        signal: AbortSignal.timeout(5000),
      });
    } catch {
      throw new ServiceUnavailableException('CatalogoService no está disponible.');
    }

    if ([401, 403, 404].includes(response.status)) {
      throw new ForbiddenException('No tienes acceso al curso o a la lección.');
    }
    if (!response.ok) {
      throw new ServiceUnavailableException('CatalogoService no pudo validar el acceso.');
    }

    let result: Partial<CursoAutorizado>;
    try {
      result = (await response.json()) as Partial<CursoAutorizado>;
    } catch {
      throw new ServiceUnavailableException('CatalogoService devolvió una respuesta inválida.');
    }
    if (
      result.autorizado !== true ||
      result.cursoId !== cursoId ||
      typeof result.titulo !== 'string' ||
      !Array.isArray(result.modulos) ||
      result.modulos.some(
        (modulo) =>
          typeof modulo.id !== 'string' ||
          typeof modulo.titulo !== 'string' ||
          !Array.isArray(modulo.lecciones) ||
          modulo.lecciones.some(
            (leccion) => typeof leccion.id !== 'string' || typeof leccion.titulo !== 'string',
          ),
      )
    ) {
      throw new ForbiddenException('CatalogoService no autorizó este contenido.');
    }
    if (
      leccionId &&
      !result.modulos.some((modulo) => modulo.lecciones.some((leccion) => leccion.id === leccionId))
    ) {
      throw new ForbiddenException('La lección no pertenece al curso.');
    }
    return result as CursoAutorizado;
  }
}
