# Contrato de ProgresoService

Esta implementación usa los siguientes acuerdos para que el servicio sea
ejecutable. UsuarioService y CatalogoService deben emitir/atender estos contratos
al integrarse; sus carpetas no se modificaron en este cambio.

## Identidad

Todas las rutas `/api/progreso/**` reciben `Authorization: Bearer <JWT>`. El
servicio valida tokens RS256 consultando el endpoint JWKS público de UsuarioService
(`JWT_JWKS_URL`). También verifica `exp`, `iss` (`JWT_ISSUER`) y `aud`
(`JWT_AUDIENCE`). Para la configuración actual, `iss` es
`http://localhost:8081` y `aud` es `aulabreve-api`. El claim `sub` es el ID
numérico del usuario como texto y `roles` es un arreglo. Progreso no toma el ID
desde parámetros o cuerpos. La llamada a Catálogo reenvía el mismo bearer token.

El servicio no necesita compartir `JWT_SECRET` ni recibir la clave privada. El
endpoint JWKS entrega solo las claves públicas y Progreso las cachea durante diez
minutos; si UsuarioService no está disponible en un primer intento de validación,
la API responde `503` y el proceso sigue activo.

## Autorización y estructura del curso

`POST {CATALOG_SERVICE_URL}{CATALOG_PROGRESS_AUTH_PATH}`

Petición:

```json
{
  "usuarioId": "usr-123",
  "cursoId": "curso-42",
  "leccionId": "leccion-7"
}
```

`leccionId` se omite al consultar el curso. Catálogo debe validar que el usuario
tenga acceso vigente al curso, que la lección pertenezca al curso y devolver la
estructura publicada vigente. Progreso no acepta IDs de módulo ni cantidades de
lecciones enviados por el navegador. Catálogo valida el JWT recibido y verifica
que `usuarioId` coincida con su claim `sub` antes de autorizar el curso.

Respuesta autorizada (`200`):

```json
{
  "autorizado": true,
  "cursoId": "curso-42",
  "titulo": "Fundamentos",
  "modulos": [
    {
      "id": "modulo-1",
      "titulo": "Inicio",
      "orden": 1,
      "lecciones": [
        { "id": "leccion-7", "titulo": "Bienvenida", "orden": 1 }
      ]
    }
  ]
}
```

Catálogo responde `401/403/404` si no hay identidad, derecho de acceso o el
contenido no pertenece al curso. Progreso devuelve `403`; errores de conexión o
respuestas `5xx` de Catálogo producen `503`.

## API de avance

`POST /api/progreso/cursos/{cursoId}/lecciones/{leccionId}/vista` registra que la
lección fue abierta. Respuesta `200`:

```json
{ "cursoId": "curso-42", "leccionId": "leccion-7", "vista": true }
```

`POST /api/progreso/cursos/{cursoId}/lecciones/{leccionId}/completar` marca la
lección como vista y completada. Mongo conserva los IDs completados como un
conjunto por usuario, curso y módulo, así que repetir la operación no duplica el
avance. Respuesta `200`:

```json
{
  "registrada": true,
  "cursoId": "curso-42",
  "leccionId": "leccion-7",
  "moduloId": "modulo-1",
  "progresoModulo": 100,
  "progresoCurso": 25
}
```

Una repetición devuelve `registrada: false` y no duplica el avance.

`GET /api/progreso/cursos/{cursoId}` responde curso, módulos, lecciones,
porcentajes y última lección vista. `GET
/api/progreso/mis-cursos` enumera cursos que el usuario empezó. Ambos calculan el
avance con la estructura actual autorizada por Catálogo.

Errores: `401` JWT ausente/inválido/expirado; `403` sin acceso; `404` curso o
lección no encontrada; `503` integración de Catálogo no disponible.

## Evento de hito

Al completar el 100% de un módulo, el mismo documento Mongo de ese módulo guarda
el evento pendiente junto al progreso. Un publicador de fondo envía el mensaje a
la cola durable `progreso.hitos` y marca la fecha de entrega tras la confirmación
del broker. Si el proceso cae después del envío y antes de marcarlo, RabbitMQ
puede recibirlo otra vez; Comunidad debe deduplicar por `eventId`.

```json
{
  "eventId": "usr-123:curso-42:modulo-1:modulo-completado:v1",
  "eventName": "progreso.modulo.completado.v1",
  "schemaVersion": 1,
  "occurredAt": "2026-01-01T12:00:00.000Z",
  "usuarioId": "usr-123",
  "cursoId": "curso-42",
  "cursoTitulo": "Fundamentos",
  "moduloId": "modulo-1",
  "moduloTitulo": "Inicio",
  "porcentaje": 100
}
```

La finalización, el porcentaje y el evento pendiente se guardan mediante una
actualización atómica del documento de progreso del módulo. La publicación es al
menos una vez. Variables RabbitMQ: `RABBITMQ_URL`,
`RABBITMQ_PROGRESS_QUEUE`, `RABBITMQ_MESSAGE_TTL_MS` y `OUTBOX_POLL_MS`.
Cada mensaje publicado tiene una expiración de 60000 ms por defecto mientras
permanece en la cola. Los mensajes ya entregados no están sujetos a ese TTL.
El registro del outbox en MongoDB se conserva después de publicar.
