export interface LeccionProgreso {
  id: string;
  titulo: string;
  vista: boolean;
  completada: boolean;
}

export interface ModuloProgreso {
  id: string;
  titulo: string;
  porcentaje: number;
  completadas: number;
  total: number;
  lecciones: LeccionProgreso[];
}

export interface CursoProgreso {
  cursoId: string;
  titulo: string;
  porcentaje: number;
  completadas: number;
  total: number;
  ultimaLeccionVistaId: string | null;
  ultimaLeccionVistaEn: string | null;
  modulos: ModuloProgreso[];
}

export interface RegistroLeccion {
  cursoId: string;
  leccionId: string;
  vista?: true;
  registrada?: boolean;
  moduloId?: string;
  progresoModulo?: number;
  progresoCurso?: number;
}
