# FrontProgreso

Área de aprendizaje dentro de la aplicación Angular compartida.

## Pantallas

- `/aprendizaje`: resumen de cursos empezados, lecciones completadas y cursos
  terminados.
- `/aprendizaje/cursos/:cursoId`: avance por módulo y lección, última actividad,
  marcar una lección como vista y completarla.

La opción **Mi aprendizaje** del menú aparece para cuentas con rol `ESTUDIANTE`.
El backend sigue siendo responsable de autenticar y comprobar el acceso al curso.

## API

El área consume rutas relativas bajo `/api/progreso` para que el navegador no
dependa de una URL interna. En desarrollo, `proxy.conf.json` envía esas llamadas a
`http://127.0.0.1:3003`. En Docker, Nginx las enruta al host `progresoservice` en
el puerto `3003`; el backend debe compartir la red Docker y ese nombre de DNS.

El interceptor adjunta el bearer token de la sesión compartida. UsuarioService
emite JWT RS256, mientras que la implementación actual de ProgresoService valida
HS256. Hay que alinear ese contrato en backend antes de que las llamadas
autenticadas puedan funcionar de punta a punta; el frontend no transforma ni
vuelve a firmar el token.
