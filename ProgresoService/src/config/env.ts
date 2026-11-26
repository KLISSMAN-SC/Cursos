export const env = {
  port: Number(process.env.PORT ?? 3003),
  mongoUri: process.env.MONGODB_URI ?? 'mongodb://localhost:27017/progreso_db',
  jwtJwksUrl: process.env.JWT_JWKS_URL ?? 'http://localhost:8081/oauth2/jwks',
  jwtIssuer: process.env.JWT_ISSUER ?? 'http://localhost:8081',
  jwtAudience: process.env.JWT_AUDIENCE ?? 'aulabreve-api',
  catalogUrl: process.env.CATALOG_SERVICE_URL ?? '',
  catalogAuthorizationPath:
    process.env.CATALOG_PROGRESS_AUTH_PATH ?? '/api/internal/progreso/autorizar',
  rabbitUrl: process.env.RABBITMQ_URL ?? '',
  rabbitQueue: process.env.RABBITMQ_PROGRESS_QUEUE ?? 'progreso.hitos',
  outboxPollMs: Number(process.env.OUTBOX_POLL_MS ?? 3000),
} as const; 
