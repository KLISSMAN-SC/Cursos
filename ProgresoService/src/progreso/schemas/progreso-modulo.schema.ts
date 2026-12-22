import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { HydratedDocument } from 'mongoose';

export interface EventoModuloCompletado {
  eventId: string;
  eventName: 'progreso.modulo.completado.v1';
  schemaVersion: 1;
  versionCurso?: number;
  occurredAt: string;
  usuarioId: string;
  cursoId: string;
  cursoTitulo: string;
  moduloId: string;
  moduloTitulo: string;
  porcentaje: 100;
}

export type ProgresoModuloDocument = HydratedDocument<ProgresoModulo>;

@Schema({ timestamps: true, collection: 'progreso_modulos' })
export class ProgresoModulo {
  @Prop({ type: String, required: true, index: true })
  usuarioId!: string;

  @Prop({ type: String, required: true, index: true })
  cursoId!: string;

  @Prop({ type: String, required: true, index: true })
  moduloId!: string;

  @Prop({ type: String, required: true, default: '' })
  cursoTitulo!: string;

  @Prop({ type: String, required: true, default: '' })
  moduloTitulo!: string;

  @Prop({ type: [String], default: [] })
  leccionesVistas!: string[];

  @Prop({ type: [String], default: [] })
  leccionesCompletadasIds!: string[];

  @Prop({ type: String, default: null })
  ultimaOperacionId!: string | null;

  @Prop({ type: String, default: null })
  ultimaLeccionVistaId!: string | null;

  @Prop({ type: Date, default: null })
  ultimaLeccionVistaEn!: Date | null;

  @Prop({ type: Number, default: 0 })
  leccionesCompletadas!: number;

  @Prop({ type: Number, default: 0 })
  totalLecciones!: number;

  @Prop({ type: Number, default: 0 })
  porcentaje!: number;

  @Prop({ type: Object, default: undefined })
  eventoModulo?: EventoModuloCompletado;

  @Prop({ type: Date, default: null })
  eventoPublicadoEn!: Date | null;
}

export const ProgresoModuloSchema = SchemaFactory.createForClass(ProgresoModulo);
ProgresoModuloSchema.index({ usuarioId: 1, cursoId: 1, moduloId: 1 }, { unique: true });
ProgresoModuloSchema.index({ eventoPublicadoEn: 1, updatedAt: 1 });
