# ComunidadService

API FastAPI/PostgreSQL de reseñas, moderación auditada, insignias y puntos.
Frontend asociado: FrontService/src/app/FrontComunidad/.

Esta continuación se desarrolla en feat/comunidad-completa a partir de
feat/comunidad-resenas. Empieza con la [guía de Comunidad completa](docs/COMUNIDAD_COMPLETA.md):
incluye actualización conservando la base, migración de datos, laboratorio Docker,
eventos de Progreso y pasos para exponer. Los contratos reales se encuentran en
[docs/contratos/ComunidadService.md](../docs/contratos/ComunidadService.md).

| Función | API | Pantalla |
| --- | --- | --- |
| Consultar reseñas y resumen | GET /api/v1/resenas?curso_id=1 | Reseñas del curso, público |
| Publicar reseña | POST /api/v1/resenas | Formulario de alumno |
| Consultar/editar la propia | GET /api/v1/resenas/mia y PATCH /api/v1/resenas/{id} | Editar mi reseña |
| Ocultar reseña con motivo | PATCH /api/v1/resenas/{id}/ocultar | Acción del administrador en la tarjeta |
| Consultar historial de moderación | GET /api/v1/admin/resenas | /comunidad/moderacion |
| Consultar puntos e insignias | GET /api/v1/mis-logros | /comunidad/logros |
| Recibir ModuloCompletado | Consumidor AMQP independiente | Mis logros actualizado |
| Comprobar identidad | GET /api/v1/sesion | Sesión compartida de FrontService |
| Estado y conexión | GET /health y GET /health/db | Documentación /docs |

## Arranque con Usuario y Angular

Sigue [la guía de integración y capturas](../GUIA_CURSOS.md). El inicio real usa
JWKS de Usuario. Las sesiones de laboratorio descritas en los documentos antiguos
requieren desactivar explícitamente JWKS en un entorno aislado sin datos reales.
El frontend usa OIDC. El generador de tokens local solo sirve para pruebas de API.

## Ejecución Python opcional

Requiere Python 3.11 o superior. Desde ComunidadService:

```powershell
py -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements-dev.txt
.\.venv\Scripts\python.exe -m alembic upgrade head
.\.venv\Scripts\python.exe -m uvicorn app.main:app --reload --port 8001
```

Para esta opción configurar en .env el PostgreSQL real al que se conectará Python.
El .env se lee desde la carpeta del servicio, no desde la terminal actual.

## Pruebas

```powershell
.\.venv\Scripts\python.exe -m pytest -q
.\.venv\Scripts\python.exe -m ruff check app tests migrations scripts
.\.venv\Scripts\python.exe -m pip check
```

Las pruebas usan SQLite aislado y JWT de prueba; no alteran bases del desarrollador.
La comprobación real de PostgreSQL debe realizarse levantando el compose.

## Organización

- app/core: configuración y verificación JWT/roles.
- app/models: resenas y moderaciones_resenas.
- app/schemas: validación estricta y respuestas públicas.
- app/services: listado, publicación y ocultamiento transaccional.
- app/routers: salud, sesión y reseñas.
- app/database: motor, sesiones y metadatos de migraciones.
- migrations/versions: migraciones reales de las tablas.
- scripts: herramienta local de sesiones, sin endpoint de autenticación ficticia.
- tests: permisos, datos, errores, persistencia y migraciones.

Implementados puntos/logros y consumo de eventos, con deduplicación por UUID y
por hito. Para consultar derechos reales de Catálogo usa compose.derechos.yaml
junto a compose.auth.yaml según la guía. PagoService todavía no registra compras.
