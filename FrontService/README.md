# FrontService

Una aplicación Angular compartida. FrontComunidad incluye consulta, publicación y
edición de reseñas, historial de moderación y Mis logros. FrontProgreso ofrece el
resumen de cursos iniciados y el detalle del avance por módulo/lección.

## Arranque con Docker

Usar el compose de ComunidadService con el perfil front, siguiendo
[la guía completa](../ComunidadService/docs/COMUNIDAD_COMPLETA.md). Abrir http://localhost:4200.
Nginx conecta `/api/comunidad/` con ComunidadService y `/api/progreso/` con el
host Docker `progresoservice:3003` cuando ese servicio está conectado a la misma
red.

## Desarrollo local

Requiere Node 24 LTS compatible con Angular 22 y npm. Desde FrontService:

```powershell
npm ci
npm start
```

El proxy de desarrollo conecta ComunidadService con `http://127.0.0.1:8001` y
ProgresoService con `http://127.0.0.1:3003`. Mantén los backends disponibles y
ajusta `proxy.conf.json` si cambias esos puertos.

```powershell
npm test -- --watch=false
npm run build
npm run build:local
```

production deshabilita la ruta de sesiones de prueba; local y ng serve la habilitan.
La carpeta de salida es dist/cursos-front/browser. El Dockerfile compila production
por defecto; el compose de pruebas elige local explícitamente.

## Reparto

- src/app/FrontComunidad: API, tipos, resumen, tarjetas, reseñas, logros y moderación.
- src/app/FrontUsuarios: sesión y cuenta de usuario.
- src/app/FrontCatalogo: reservada para Catálogo.
- src/app/FrontPagos: reservada para Pagos.
- src/app/FrontProgreso: mi aprendizaje y avance por curso.
- src/app/core/auth: identidad verificada por backend y almacenamiento de sesión.
- src/app/core/http: interceptor que adjunta el JWT compartido a las APIs que lo requieren.
- src/app/app.routes.ts y app.config.ts: rutas y configuración globales compartidas.

La sesión compartida actual acepta un JWT y consulta /api/v1/sesion antes de
habilitar funciones por rol. No se confía en decodificar el rol en el navegador.
El token elegido vive en sessionStorage; no se guardan contraseñas ni claves
privadas. Al integrar UsuarioService, conectar su login real con este adaptador y
coordinar el interceptor de las otras áreas: el actual no envía tokens a dominios
ajenos ni a rutas de otros servicios.

Cada área contiene pages, components, services y models. Las pruebas .spec.ts se
ubican junto al código. Coordinar cambios a rutas, core, dependencias y estilos
comunes; cada integrante continúa su backend y pantallas en una rama propia.
