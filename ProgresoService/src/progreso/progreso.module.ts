import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { OutboxPublisher } from '../hitos/outbox.publisher';
import { AuthGuard } from '../common/auth.guard';
import { CatalogoClient } from '../common/catalogo.client';
import { ProgresoModulo, ProgresoModuloSchema } from './schemas/progreso-modulo.schema';
import { ProgresoController } from './progreso.controller';
import { ProgresoRepository } from './progreso.repository';
import { ProgresoService } from './progreso.service';

@Module({
  imports: [
    MongooseModule.forFeature([{ name: ProgresoModulo.name, schema: ProgresoModuloSchema }]),
  ],
  controllers: [ProgresoController],
  providers: [
    ProgresoService,
    ProgresoRepository,
    CatalogoClient,
    AuthGuard,
    OutboxPublisher,
  ],
})
export class ProgresoModule {}
