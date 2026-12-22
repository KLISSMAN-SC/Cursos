import { ForbiddenException, HttpException, Injectable, NotFoundException } from '@nestjs/common';
import { CatalogoClient, CursoAutorizado, ModuloCatalogo } from '../common/catalogo.client';
import { ProgresoRepository, ContextoModulo } from './progreso.repository';

interface LeccionAvance {
  id: string;
  titulo: string;
  vista: boolean;
  completada: boolean;
}

@Injectable()
export class ProgresoService {
  constructor(
    private readonly repository: ProgresoRepository,
    private readonly catalogo: CatalogoClient,
  ) {}

  async marcarVista(
    usuarioId: string,
    cursoId: string,
    leccionId: string,
    token: string,
  ): Promise<{ cursoId: string; leccionId: string; vista: true }> {
    const curso = await this.catalogo.obtenerCursoAutorizado(usuarioId, cursoId, token, leccionId);
    const { modulo } = this.buscarLeccion(curso, leccionId);
    await this.repository.marcarVista(this.contexto(usuarioId, curso, modulo), leccionId);
    return { cursoId, leccionId, vista: true };
  }

  async completarLeccion(
    usuarioId: string,
    cursoId: string,
    leccionId: string,
    token: string,
  ): Promise<Record<string, unknown>> {
    const curso = await this.catalogo.obtenerCursoAutorizado(usuarioId, cursoId, token, leccionId);
    const { modulo } = this.buscarLeccion(curso, leccionId);
    const resultado = await this.repository.registrarCompletada(
      this.contexto(usuarioId, curso, modulo),
      leccionId,
    );
    const avancesCurso = await this.repository.obtenerModulos(usuarioId, cursoId);
    const avancesPorModulo = new Map(
      avancesCurso.map((avance) => [avance.moduloId, new Set(avance.leccionesCompletadasIds ?? [])]),
    );
    const totalLeccionesCurso = curso.modulos.reduce((total, item) => total + item.lecciones.length, 0);
    const completadasActuales = curso.modulos.reduce(
      (total, item) =>
        total + item.lecciones.filter((leccion) => avancesPorModulo.get(item.id)?.has(leccion.id)).length,
      0,
    );

    return {
      registrada: resultado.registrada,
      cursoId,
      leccionId,
      moduloId: modulo.id,
      progresoModulo: resultado.progresoModulo.porcentaje,
      progresoCurso: totalLeccionesCurso
        ? Math.min(100, Math.floor((completadasActuales / totalLeccionesCurso) * 100))
        : 0,
    };
  }

  async obtenerCurso(
    usuarioId: string,
    cursoId: string,
    token: string,
  ): Promise<Record<string, unknown>> {
    const curso = await this.catalogo.obtenerCursoAutorizado(usuarioId, cursoId, token);
    return this.construirResumen(usuarioId, curso);
  }

  async listarCursos(usuarioId: string, token: string): Promise<Record<string, unknown>[]> {
    const ids = await this.catalogo.listarInscritos(token);
    const resumenes: Record<string, unknown>[] = [];
    for (const cursoId of ids) {
      try {
        const curso = await this.catalogo.obtenerCursoAutorizado(usuarioId, cursoId, token);
        resumenes.push(await this.construirResumen(usuarioId, curso));
      } catch (error) {
        if (error instanceof ForbiddenException || (error instanceof HttpException && error.getStatus() === 404)) {
          continue;
        }
        throw error;
      }
    }
    return resumenes;
  }

  private async construirResumen(
    usuarioId: string,
    curso: CursoAutorizado,
  ): Promise<Record<string, unknown>> {
    const avances = await this.repository.obtenerModulos(usuarioId, curso.cursoId);
    const avancesPorModulo = new Map(avances.map((avance) => [avance.moduloId, avance]));
    const ultimaVista = await this.repository.obtenerUltimaVista(usuarioId, curso.cursoId);
    const modulos = curso.modulos.map((modulo) => {
      const avance = avancesPorModulo.get(modulo.id);
      const completadasPorId = new Set(avance?.leccionesCompletadasIds ?? []);
      const vistas = new Set(avance?.leccionesVistas ?? []);
      const lecciones: LeccionAvance[] = modulo.lecciones.map((leccion) => ({
        id: leccion.id,
        titulo: leccion.titulo,
        vista: vistas.has(leccion.id),
        completada: completadasPorId.has(leccion.id),
      }));
      const count = lecciones.filter((leccion) => leccion.completada).length;
      return {
        id: modulo.id,
        titulo: modulo.titulo,
        porcentaje: modulo.lecciones.length ? Math.floor((count / modulo.lecciones.length) * 100) : 0,
        completadas: count,
        total: modulo.lecciones.length,
        lecciones,
      };
    });
    const completadasActuales = curso.modulos.reduce((total, modulo) => {
      const completadas = new Set(avancesPorModulo.get(modulo.id)?.leccionesCompletadasIds ?? []);
      return total + modulo.lecciones.filter((leccion) => completadas.has(leccion.id)).length;
    }, 0);
    const totalCurso = curso.modulos.reduce((total, modulo) => total + modulo.lecciones.length, 0);

    return {
      cursoId: curso.cursoId,
      titulo: curso.titulo,
      porcentaje: totalCurso ? Math.min(100, Math.floor((completadasActuales / totalCurso) * 100)) : 0,
      completadas: completadasActuales,
      total: totalCurso,
      ultimaLeccionVistaId: ultimaVista?.ultimaLeccionVistaId ?? null,
      ultimaLeccionVistaEn: ultimaVista?.ultimaLeccionVistaEn ?? null,
      modulos,
    };
  }

  private buscarLeccion(
    curso: CursoAutorizado,
    leccionId: string,
  ): { modulo: ModuloCatalogo } {
    const modulo = curso.modulos.find((item) => item.lecciones.some((leccion) => leccion.id === leccionId));
    if (!modulo) throw new NotFoundException('No se encontró la lección en el curso.');
    return { modulo };
  }

  private contexto(usuarioId: string, curso: CursoAutorizado, modulo: ModuloCatalogo): ContextoModulo {
    return {
      usuarioId,
      cursoId: curso.cursoId,
      cursoTitulo: curso.titulo,
      versionCurso: curso.versionCurso,
      moduloId: modulo.id,
      moduloTitulo: modulo.titulo,
      totalLecciones: modulo.lecciones.length,
      leccionIds: modulo.lecciones.map((leccion) => leccion.id),
    };
  }
}
