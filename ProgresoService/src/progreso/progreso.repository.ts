import { Injectable } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model, PipelineStage } from 'mongoose';
import { randomUUID } from 'node:crypto';
import {
  EventoModuloCompletado,
  ProgresoModulo,
  ProgresoModuloDocument,
} from './schemas/progreso-modulo.schema';

export interface ContextoModulo {
  usuarioId: string;
  cursoId: string;
  cursoTitulo: string;
  versionCurso?: number;
  moduloId: string;
  moduloTitulo: string;
  totalLecciones: number;
  leccionIds: string[];
}

@Injectable()
export class ProgresoRepository {
  constructor(
    @InjectModel(ProgresoModulo.name)
    private readonly modulos: Model<ProgresoModuloDocument>,
  ) {}

  async marcarVista(contexto: ContextoModulo, leccionId: string): Promise<void> {
    const filtro = this.filtro(contexto);
    const actualizacion = {
      $set: {
        cursoTitulo: contexto.cursoTitulo,
        moduloTitulo: contexto.moduloTitulo,
        totalLecciones: contexto.totalLecciones,
        ultimaLeccionVistaId: leccionId,
        ultimaLeccionVistaEn: new Date(),
      },
      $addToSet: { leccionesVistas: leccionId },
    };

    try {
      await this.modulos.findOneAndUpdate(filtro, actualizacion, {
        upsert: true,
        new: true,
        setDefaultsOnInsert: true,
      });
    } catch (error) {
      if (!this.esDuplicado(error)) throw error;
      await this.modulos.findOneAndUpdate(filtro, actualizacion, { new: true });
    }
  }

  async registrarCompletada(
    contexto: ContextoModulo,
    leccionId: string,
  ): Promise<{ registrada: boolean; progresoModulo: ProgresoModuloDocument }> {
    const filtro = this.filtro(contexto);
    const operacionId = randomUUID();
    const fecha = new Date();
    const actuales = {
      $filter: {
        input: { $ifNull: ['$leccionesCompletadasIds', []] },
        as: 'leccionId',
        cond: { $in: ['$$leccionId', { $literal: contexto.leccionIds }] },
      },
    };
    const completadas = { $setUnion: [actuales, { $literal: [leccionId] }] };
    const cantidad = { $size: completadas };
    const evento: EventoModuloCompletado = {
      eventId: `${contexto.usuarioId}:${contexto.cursoId}:${contexto.moduloId}:modulo-completado:v1`,
      eventName: 'progreso.modulo.completado.v1',
      schemaVersion: 1,
      occurredAt: fecha.toISOString(),
      usuarioId: contexto.usuarioId,
      cursoId: contexto.cursoId,
      cursoTitulo: contexto.cursoTitulo,
      versionCurso: contexto.versionCurso,
      moduloId: contexto.moduloId,
      moduloTitulo: contexto.moduloTitulo,
      porcentaje: 100,
    };

    const pipeline: PipelineStage[] = [
      {
        $set: {
          usuarioId: { $literal: contexto.usuarioId },
          cursoId: { $literal: contexto.cursoId },
          moduloId: { $literal: contexto.moduloId },
          cursoTitulo: { $literal: contexto.cursoTitulo },
          moduloTitulo: { $literal: contexto.moduloTitulo },
          totalLecciones: { $literal: contexto.totalLecciones },
          leccionesVistas: {
            $setUnion: [{ $ifNull: ['$leccionesVistas', []] }, { $literal: [leccionId] }],
          },
          leccionesCompletadasIds: completadas,
          leccionesCompletadas: cantidad,
          porcentaje: {
            $cond: [
              { $gt: [{ $literal: contexto.totalLecciones }, 0] },
              { $min: [100, { $floor: { $multiply: [{ $divide: [cantidad, contexto.totalLecciones] }, 100] } }] },
              0,
            ],
          },
          ultimaLeccionVistaId: { $literal: leccionId },
          ultimaLeccionVistaEn: fecha,
          ultimaOperacionId: {
            $cond: [
              { $in: [{ $literal: leccionId }, actuales] },
              '$ultimaOperacionId',
              { $literal: operacionId },
            ],
          },
          eventoModulo: {
            $cond: [
              {
                $and: [
                  { $eq: [{ $ifNull: ['$eventoModulo', null] }, null] },
                  { $gt: [contexto.totalLecciones, 0] },
                  { $gte: [cantidad, contexto.totalLecciones] },
                ],
              },
              { $literal: evento },
              { $ifNull: ['$eventoModulo', null] },
            ],
          },
          eventoPublicadoEn: { $ifNull: ['$eventoPublicadoEn', null] },
          createdAt: { $ifNull: ['$createdAt', fecha] },
          updatedAt: fecha,
        },
      },
    ];

    let progresoModulo: ProgresoModuloDocument | null;
    try {
      progresoModulo = await this.modulos.findOneAndUpdate(filtro, pipeline, { updatePipeline: true,
        upsert: true,
        new: true,
      });
    } catch (error) {
      if (!this.esDuplicado(error)) throw error;
      progresoModulo = await this.modulos.findOneAndUpdate(filtro, pipeline, { updatePipeline: true, new: true });
    }
    if (!progresoModulo) throw new Error('No se pudo guardar el progreso de la lección.');
    return {
      registrada: progresoModulo.ultimaOperacionId === operacionId,
      progresoModulo,
    };
  }

  async obtenerModulos(usuarioId: string, cursoId: string): Promise<ProgresoModuloDocument[]> {
    return this.modulos.find({ usuarioId, cursoId }).lean<ProgresoModuloDocument[]>();
  }

  async obtenerUltimaVista(usuarioId: string, cursoId: string): Promise<ProgresoModuloDocument | null> {
    return this.modulos
      .findOne({ usuarioId, cursoId, ultimaLeccionVistaEn: { $ne: null } })
      .sort({ ultimaLeccionVistaEn: -1 })
      .lean<ProgresoModuloDocument>();
  }

  async listarCursos(usuarioId: string): Promise<string[]> {
    return this.modulos.distinct('cursoId', {
      usuarioId,
      $or: [
        { leccionesVistas: { $ne: [] } },
        { leccionesCompletadasIds: { $ne: [] } },
      ],
    });
  }

  async listarEventosPendientes(): Promise<ProgresoModuloDocument[]> {
    return this.modulos
      .find({ eventoModulo: { $ne: null }, eventoPublicadoEn: null })
      .sort({ updatedAt: 1 })
      .limit(20)
      .exec();
  }

  async marcarEventoPublicado(id: string): Promise<void> {
    await this.modulos.updateOne(
      { _id: id, eventoPublicadoEn: null },
      { $set: { eventoPublicadoEn: new Date() } },
    );
  }

  private filtro(contexto: ContextoModulo) {
    return {
      usuarioId: contexto.usuarioId,
      cursoId: contexto.cursoId,
      moduloId: contexto.moduloId,
    };
  }

  private esDuplicado(error: unknown): boolean {
    return (
      typeof error === 'object' &&
      error !== null &&
      'code' in error &&
      (error as { code?: number }).code === 11000
    );
  }
}
