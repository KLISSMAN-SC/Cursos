export const env = {
  port: Number(process.env.PORT ?? 3003),
  mongoUri: process.env.MONGODB_URI ?? 'mongodb://localhost:27017/progreso_db',
  jwtSecret: process.env.JWT_SECRET ?? '',
  jwtIssuer: process.env.JWT_ISSUER ?? '',
  catalogUrl: process.env.CATALOG_SERVICE_URL ?? '',
  catalogAuthorizationPath:
    process.env.CATALOG_PROGRESS_AUTH_PATH ?? '/api/internal/progreso/autorizar',
  rabbitUrl: process.env.RABBITMQ_URL ?? '',
  rabbitQueue: process.env.RABBITMQ_PROGRESS_QUEUE ?? 'progreso.hitos',
  outboxPollMs: Number(process.env.OUTBOX_POLL_MS ?? 3000),
} as const; 
