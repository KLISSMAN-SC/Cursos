# Gateway de Usuario, Catálogo y Pago

El navegador llama al mismo origen del frontend. En Docker, Nginx reenvía las
peticiones. Con `npm start`, el servidor de desarrollo carga `proxy.conf.cjs`,
que usa las rutas de `proxy.conf.json`. Las pantallas siguen en `app.routes.ts`.

| Petición desde Angular | Destino en Docker | Uso |
| --- | --- | --- |
| POST `/api/usuarios/register` | `usuario-service:8081/api/v1/users/register` | Registro público |
| GET o PATCH `/api/usuarios/me` | `usuario-service:8081/api/v1/users/me` | Perfil con JWT |
| POST `/api/usuarios/me/password` | `usuario-service:8081/api/v1/users/me/password` | Cambio de contraseña con JWT |
| GET `/api/catalogo/courses` | `catalogo-service:8082/api/v1/courses` | Cursos públicos, con filtros y paginación |
| GET `/api/catalogo/categories` o `/api/catalogo/tags` | `catalogo-service:8082/api/v1/categories` o `/api/v1/tags` | Categorías y etiquetas públicas |
| `/api/catalogo/admin/…` | `catalogo-service:8082/api/v1/admin/…` | Administración con JWT |
| `/api/pagos` y subrutas | `pagoservice:8002/api/pagos` y subrutas | Ruta provisional con JWT |

El proxy local usa 127.0.0.1 y los mismos puertos para estas tres API.
El filtro de Angular añade el token de sesión a las rutas privadas del mismo
origen. El registro y las consultas públicas de Catálogo no lo necesitan.
Usuario y Catálogo mantienen la validación del JWT. El proveedor OpenID Connect
conserva el emisor `http://localhost:8081` y el retorno `/auth/callback`.
El cambio cubre la API REST de cuenta y no modifica el servidor de identidad.

## Ejecución y comprobación

En Windows, desde la raíz del repositorio y con Docker Desktop activo,
ejecuta `.\INICIAR.cmd`. Este comando reconstruye el front y usa el archivo
`ComunidadService/compose.auth.yaml`, que conecta `frontservice` a la red
`aula2-identidad` y conserva la red de Comunidad y Progreso. Para usar
`npm start` en su lugar, deja libre el puerto 4200 y ejecuta los backends.

Con Node 24 puedes probar el front en otra terminal, sin iniciar sesión.

```powershell
node .\FrontService\scripts\probar-gateway.mjs http://localhost:4200
```

El script usa solo GET. Espera HTML para la pantalla, JSON para cursos,
401 para el perfil y la administración sin sesión, 404 para una ruta interna
y 503 para Pago mientras su backend esté pendiente. Si cambia el puerto del
front, ajusta el último argumento. El emisor OIDC y sus URL de retorno deben
coincidir con el registro del cliente para iniciar sesión.

Para comprobar el perfil con una sesión real, abre las herramientas del
navegador, entra en Red y visita `/usuarios/mi-cuenta` tras iniciar sesión.
Busca `GET /api/usuarios/me` con respuesta 200. No muestres el token ni los
datos personales en la captura.

## Pago pendiente

En la base revisada, PagoService carece de servidor HTTP. El nombre
`pagoservice`, el puerto 8002 y el prefijo `/api/pagos` son provisionales.
Al implementar Pago, conecta su contenedor a `aula2-identidad` con ese alias
y valida el JWT dentro del servicio. Para desarrollo publica el puerto en
127.0.0.1. Si el contrato final cambia, actualiza `nginx.conf`,
`proxy.conf.json` y la expectativa del script de prueba.
El código 503 indica indisponibilidad, nunca una compra aprobada.

## Evidencia para la entrega

1. En `FrontService/nginx.conf`, captura los tres bloques de Usuario, Catálogo y Pago con sus directivas `proxy_pass`.
2. En `FrontService/proxy.conf.json`, muestra el mapeo equivalente para desarrollo.
3. En `FrontService/src/app/core/auth/session.service.ts`, muestra `USUARIOS_API`.
4. En `FrontService/src/app/core/http/auth.interceptor.ts`, muestra el filtro de origen y el encabezado `Authorization`.
5. En `ComunidadService/compose.auth.yaml`, muestra la red de `frontservice`. Añade el resultado del script de comprobación.
