import {
  Controller,
  Get,
  Headers,
  HttpCode,
  HttpStatus,
  Param,
  Post,
  Req,
  UseGuards,
} from '@nestjs/common';
import { AuthGuard, RequestAutenticada } from '../common/auth.guard';
import { ProgresoService } from './progreso.service';

@Controller('progreso')
@UseGuards(AuthGuard)
export class ProgresoController {
  constructor(private readonly progreso: ProgresoService) {}

  @Get('mis-cursos')
  listarCursos(@Req() request: RequestAutenticada, @Headers('authorization') auth?: string) {
    return this.progreso.listarCursos(request.usuario.id, this.token(auth));
  }

  @Get('cursos/:cursoId')
  obtenerCurso(
    @Req() request: RequestAutenticada,
    @Param('cursoId') cursoId: string,
    @Headers('authorization') auth?: string,
  ) {
    return this.progreso.obtenerCurso(request.usuario.id, cursoId, this.token(auth));
  }

  @Post('cursos/:cursoId/lecciones/:leccionId/vista')
  @HttpCode(HttpStatus.OK)
  marcarVista(
    @Req() request: RequestAutenticada,
    @Param('cursoId') cursoId: string,
    @Param('leccionId') leccionId: string,
    @Headers('authorization') auth?: string,
  ) {
    return this.progreso.marcarVista(request.usuario.id, cursoId, leccionId, this.token(auth));
  }

  @Post('cursos/:cursoId/lecciones/:leccionId/completar')
  @HttpCode(HttpStatus.OK)
  completarLeccion(
    @Req() request: RequestAutenticada,
    @Param('cursoId') cursoId: string,
    @Param('leccionId') leccionId: string,
    @Headers('authorization') auth?: string,
  ) {
    return this.progreso.completarLeccion(request.usuario.id, cursoId, leccionId, this.token(auth));
  }

  private token(auth?: string): string {
    return auth?.replace(/^Bearer\s+/i, '') ?? '';
  }
}
