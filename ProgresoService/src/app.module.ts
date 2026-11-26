import { Module } from '@nestjs/common';
import { ConfigModule, ConfigService } from '@nestjs/config';
import { MongooseModule } from '@nestjs/mongoose';
import { env } from './config/env';
import { HealthController } from './health/health.controller';
import { ProgresoModule } from './progreso/progreso.module';

@Module({
  imports: [
    ConfigModule.forRoot({ isGlobal: true }),
    MongooseModule.forRootAsync({
      inject: [ConfigService],
      useFactory: (config: ConfigService) => ({
        uri: config.get<string>('MONGODB_URI', env.mongoUri),
        serverSelectionTimeoutMS: 5000,
      }),
    }),
    ProgresoModule,
  ],
  controllers: [HealthController],
})
export class AppModule {}
