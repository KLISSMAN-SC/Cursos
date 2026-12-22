import { createHash } from 'node:crypto';
import { Injectable, Logger, OnModuleDestroy, OnModuleInit } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { ChannelModel, ConfirmChannel, connect } from 'amqplib';
import { env } from '../config/env';
import { ProgresoRepository } from '../progreso/progreso.repository';

@Injectable()
export class OutboxPublisher implements OnModuleInit, OnModuleDestroy {
  private readonly logger = new Logger(OutboxPublisher.name);
  private timer?: NodeJS.Timeout;
  private channel?: ConfirmChannel;
  private connection?: ChannelModel;
  private processing = false;

  constructor(
    private readonly config: ConfigService,
    private readonly repository: ProgresoRepository,
  ) {}

  onModuleInit(): void {
    const rabbitUrl = this.config.get<string>('RABBITMQ_URL', env.rabbitUrl);
    if (!rabbitUrl) {
      this.logger.warn('RabbitMQ no está configurado; los hitos quedan guardados en el outbox.');
      return;
    }
    const interval = this.config.get<number>('OUTBOX_POLL_MS', env.outboxPollMs);
    this.timer = setInterval(() => void this.publicarPendientes(), Math.max(500, interval));
    this.timer.unref();
    void this.publicarPendientes();
  }

  async onModuleDestroy(): Promise<void> {
    if (this.timer) clearInterval(this.timer);
    await this.cerrarConexion();
  }

  private async publicarPendientes(): Promise<void> {
    if (this.processing) return;
    this.processing = true;
    try {
      const pendientes = await this.repository.listarEventosPendientes();
      if (!pendientes.length) return;
      const channel = await this.obtenerCanal();
      const queue = this.config.get<string>('RABBITMQ_PROGRESS_QUEUE', env.rabbitQueue);
      for (const progreso of pendientes) {
        if (!progreso.eventoModulo) continue;
        const evento = progreso.eventoModulo;
        // Conserva el mensaje original para progreso.hitos. El UUID de Comunidad
        // se deriva del hito persistido para reconocer los reintentos.
        if (evento.versionCurso) {
          const destino = this.config.get<string>('COMUNIDAD_EVENT_QUEUE', 'comunidad.modulos');
          await channel.checkQueue(destino);
          const bytes = createHash('sha256').update(evento.eventId).digest().subarray(0, 16);
          bytes[6] = (bytes[6] & 15) | 128;
          bytes[8] = (bytes[8] & 63) | 128;
          const hex = bytes.toString('hex');
          const id = [hex.slice(0,8),hex.slice(8,12),hex.slice(12,16),hex.slice(16,20),hex.slice(20)].join('-');
          const aviso = {
            evento_id: id, tipo: 'ModuloCompletado', estudiante_id: Number(evento.usuarioId),
            curso_id: Number(evento.cursoId), version_curso: evento.versionCurso,
            modulo_id: Number(evento.moduloId), completado_en: evento.occurredAt,
          };
          await new Promise<void>((resolve, reject) => {
            channel.sendToQueue(destino, Buffer.from(JSON.stringify(aviso)),
              { persistent: true, contentType: 'application/json', messageId: id },
              (error) => error ? reject(error) : resolve());
          });
        }
        const message = Buffer.from(JSON.stringify(evento));
        await new Promise<void>((resolve, reject) => {
          channel.sendToQueue(
            queue,
            message,
            {
              persistent: true,
              contentType: 'application/json',
              messageId: progreso.eventoModulo?.eventId,
              expiration: String(this.config.get<number>('RABBITMQ_MESSAGE_TTL_MS', 60000)),
            },
            (error) => (error ? reject(error) : resolve()),
          );
        });
        await this.repository.marcarEventoPublicado(progreso.id);
      }
    } catch (error) {
      const detail = error instanceof Error ? error.message : String(error);
      this.logger.warn(`No se pudo publicar el outbox; se reintentará: ${detail}`);
      await this.cerrarConexion();
    } finally {
      this.processing = false;
    }
  }

  private async obtenerCanal(): Promise<ConfirmChannel> {
    if (this.channel) return this.channel;
    const url = this.config.get<string>('RABBITMQ_URL', env.rabbitUrl);
    if (!url) throw new Error('RABBITMQ_URL no está configurada');
    this.connection = await connect(url);
    this.connection.on('error', (error) => {
      this.logger.warn(`Conexión RabbitMQ interrumpida: ${error.message}`);
      void this.cerrarConexion();
    });
    this.channel = await this.connection.createConfirmChannel();
    const queue = this.config.get<string>('RABBITMQ_PROGRESS_QUEUE', env.rabbitQueue);
    await this.channel.assertQueue(queue, { durable: true });
    return this.channel;
  }

  private async cerrarConexion(): Promise<void> {
    const channel = this.channel;
    const connection = this.connection;
    this.channel = undefined;
    this.connection = undefined;
    try {
      await channel?.close();
    } catch {
      // La conexión puede haberse cerrado por una caída de RabbitMQ.
    }
    try {
      await connection?.close();
    } catch {
      // La conexión puede haberse cerrado por una caída de RabbitMQ.
    }
  }
}
