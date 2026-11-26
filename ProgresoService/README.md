# ProgresoService

Backend NestJS con MongoDB. Su área de interfaz es
`FrontService/src/app/FrontProgreso/`; este servicio no contiene frontend.

Registra las lecciones vistas y completadas, mantiene porcentajes por módulo,
calcula el avance del curso y entrega a Comunidad el evento de módulo completado
por RabbitMQ. La identidad se obtiene de JWT y la autorización del contenido se
valida con CatalogoService.

## Requisitos

- Node.js 22 o superior.
- MongoDB.
- UsuarioService y CatalogoService disponibles para integración completa.
- RabbitMQ para entregar eventos; si no está configurado, los hitos permanecen
  guardados en MongoDB y se publicarán al configurar RabbitMQ.

## Ejecución local

```powershell
cd ProgresoService
Copy-Item .env.example .env
npm ci
npm run start:dev
```

Configura `JWT_SECRET` igual al secreto HS256 de UsuarioService y ajusta
`CATALOG_SERVICE_URL`, `MONGODB_URI` y `RABBITMQ_URL` en `.env`.

```powershell
npm run build
npm start
```

El servicio escucha por defecto en `http://localhost:3003`. Salud:
`GET /api/health`.

## API

Las operaciones de progreso requieren `Authorization: Bearer <JWT>`.

- `GET /api/progreso/mis-cursos`
- `GET /api/progreso/cursos/:cursoId`
- `POST /api/progreso/cursos/:cursoId/lecciones/:leccionId/vista`
- `POST /api/progreso/cursos/:cursoId/lecciones/:leccionId/completar`

Consulta [docs/CONTRATO.md](docs/CONTRATO.md) para los cuerpos de integración,
respuestas y el evento de Comunidad.
