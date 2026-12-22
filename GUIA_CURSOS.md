# AulaBreve · Sesión de Comunidad y expiración de mensajes

Trabaja en una copia del proyecto. El ZIP conserva la raíz Cursos-main. Si ya tienes un clon, crea una rama y copia el contenido de Cursos-main sobre la raíz del clon, incluyendo .github. Conserva tus archivos .env, .secrets y volúmenes. No subas credenciales ni tokens.

## Capturas para el ingeniero

Abre la carpeta en VS Code. Con Ctrl+P escribe la ruta seguida de dos puntos y el número de línea. Las referencias corresponden al ZIP corregido.

| Evidencia | Archivo | Líneas |
|---|---|---|
| Consulta de derechos | catalogo-service/src/main/java/com/aulabreve/catalogo/controller/DerechoController.java | 22–44 |
| Credencial interna | catalogo-service/src/main/java/com/aulabreve/catalogo/config/DerechosSecurityConfig.java | 21–39 |
| Acceso solo con estado ACTIVO | ComunidadService/app/clients/catalogo.py | 27–59 |
| Retención de un minuto, cola exclusiva y publicación | ComunidadService/scripts/prueba_ttl.py | 6–16 |
| Conteo sin consumo antes y después del minuto | ComunidadService/scripts/prueba_ttl.py | 18–43 |
| Enrutamiento de Comunidad y Progreso | FrontService/nginx.conf | 23–43 |
| Autorización delegada por Nginx para Comunidad | FrontService/nginx.conf | 13–30 |
| Claves públicas de Usuario | ComunidadService/app/core/security.py | 28–46 |
| JWT Authorizer, firma RS256, emisor y audiencia | ComunidadService/app/core/security.py | 58–89 |
| Permisos de estudiante y moderador | ComunidadService/app/core/security.py | 103–112 |
| Envío de Authorization desde Angular | FrontService/src/app/core/http/auth.interceptor.ts | 6–19 |
| Emisión de roles y audiencia | usuario-service/src/main/java/com/aulabreve/usuario/config/AuthorizationServerConfig.java | 157–171 |

Para una entrega breve usa las dos primeras capturas, la salida real de RabbitMQ, las líneas 13–43 de Nginx y las líneas 58–89 de security.py. No muestres tokens, contraseñas ni datos personales.

## Arranque en Windows con Docker Desktop y PowerShell

Abre PowerShell en la raíz de Cursos-main. Si tienes los servicios anteriores, utiliza sus mismas carpetas y credenciales. No ejecutes down -v. Los siguientes pasos presuponen puertos locales 4200, 5433, 8001, 8081, 8082, 5434 y 15672 libres para estos servicios.

### 1. Usuario

```powershell
cd usuario-service
if (!(Test-Path .env)) { Copy-Item .env.example .env }
notepad .env
```

En una instalación nueva completa USUARIO_DB_PASSWORD y AUTH_KEYSTORE_PASSWORD con valores locales distintos y largos, sin comillas ni espacios. Si ya tienes datos y claves, conserva sus valores. Guarda el archivo y continúa.

```powershell
.\scripts\02-generar-claves.ps1
docker compose -f compose.usuario.yml up -d --build
```

Espera el inicio de Spring. Abre http://localhost:8081/oauth2/jwks y comprueba que aparece una lista keys con una clave RSA. Si falla, revisa docker compose -f compose.usuario.yml logs --tail 80 usuario-service. No compartas los registros sin revisarlos.

### 2. Iniciar Catálogo y crear la tabla de derechos

Desde usuario-service, con la red de Usuario ya creada, ejecuta en PowerShell:

```powershell
cd ../catalogo-service
if (!(Test-Path .env)) { Copy-Item .env.example .env }
notepad .env
```

Define CATALOGO_DB_PASSWORD y COMUNIDAD_CATALOGO_SERVICE_TOKEN. Para el token usa un secreto aleatorio largo distinto de las contraseñas. Puedes generarlo localmente con un gestor de contraseñas. Usa exactamente ese mismo secreto en ComunidadService/.env. No lo incluyas en Angular ni en las capturas. Si ya tenías PostgreSQL, conserva las credenciales existentes.

```powershell
docker compose -f compose.catalogo.yml --profile api up -d --build
docker compose -f compose.catalogo.yml logs --tail 40 catalogo-service
```

Comprueba http://localhost:8082/actuator/health. Flyway aplica V2__derechos_curso.sql al arrancar. No necesitas ejecutar manualmente la migración. La base se mantiene en su propio volumen. Para los pasos siguientes no uses compose.demo.yaml, que conecta el simulador.

### 3. Comunidad y frontend


```powershell
cd ../ComunidadService
if (!(Test-Path .env)) { Copy-Item .env.example .env }
notepad .env
```

Copia en COMUNIDAD_CATALOGO_SERVICE_TOKEN el secreto de Catálogo. Configura COMUNIDAD_DB_PASSWORD y COMUNIDAD_RABBITMQ_PASSWORD en instalaciones nuevas. Conserva los valores que ya usa tu instalación. Si el .env es antiguo, actualiza las variables JWT según .env.example. El archivo compose.auth.yaml usa la red aula2-identidad creada en el paso anterior. El emisor público sigue siendo http://localhost:8081 aunque el contenedor descargue las claves por http://usuario-service:8081/oauth2/jwks.

```powershell
$archivos = @("-f","compose.yaml","-f","compose.auth.yaml","-f","compose.derechos.yaml")
docker compose @archivos build comunidadservice
docker compose @archivos up -d comunidad-db
docker compose @archivos run --rm comunidadservice python -m alembic upgrade head
docker compose @archivos --profile front up -d --build frontservice
docker compose @archivos exec frontservice nginx -t
```

En esta demostración usa el frontend de Docker para pasar por Nginx. El servidor de desarrollo de Angular utiliza proxy.conf.json y no ejecuta Nginx. La ruta a Progreso necesita su servicio disponible como progresoservice:3003 en la red del frontend. Los comandos anteriores levantan Usuario, Catálogo, Comunidad y frontend con sus bases.

### 4. Comprobar la sesión

1. Abre http://localhost:4200/usuarios/ingreso y entra con una cuenta de estudiante. Si es una instalación nueva, regístrate en /usuarios/registro. Utiliza localhost para coincidir con la redirección OIDC.
2. Abre F12, selecciona Red, visita http://localhost:4200/comunidad/logros y busca mis-logros. Con identidad y base correctas se espera HTTP 200, aunque no haya logros. Captura el método, URL y estado con los encabezados ocultos.
3. Sin sesión, abre http://localhost:4200/api/comunidad/api/v1/mis-logros en una ventana privada. Se espera 401. Abrir una URL directamente no ejecuta el interceptor de Angular.
4. Un 403 corresponde a permisos insuficientes. Para moderar se requiere MODERADOR_COMUNIDAD. ADMIN_CATALOGO por sí solo no concede acceso. Un 503 en sesión puede indicar un problema al consultar JWKS. Comprueba que ambos contenedores estén en aula2-identidad.

### 5. Demostrar el derecho a publicar y editar

La consulta se hace de servidor a servidor. El ID del estudiante viene del JWT verificado por Comunidad. Abrir la URL de Catálogo sin la credencial de servicio debe devolver 401. La lectura pública de reseñas no requiere esta consulta.

Para la prueba usa una base de desarrollo. Anota tu ID de estudiante desde la respuesta de /api/v1/users/me tras iniciar sesión. Desde ComunidadService entra a PostgreSQL de Catálogo con estos comandos. Adapta usuario y base si cambiaste sus nombres.

```powershell
cd ../catalogo-service
docker compose -f compose.catalogo.yml exec catalogo-db psql -U catalogo_user -d catalogo_db
```

En psql consulta los cursos disponibles. Si la tabla está vacía, puedes crear una categoría y un curso de laboratorio con estas instrucciones opcionales. Solo crean el identificador del curso para la prueba de derechos.

```sql
SELECT id, slug FROM cursos ORDER BY id;
INSERT INTO categorias(nombre,slug) VALUES ('Laboratorio de permisos','laboratorio-permisos')
ON CONFLICT (slug) DO NOTHING;
INSERT INTO cursos(categoria_id,slug)
SELECT id,'curso-de-prueba' FROM categorias WHERE slug='laboratorio-permisos'
ON CONFLICT (slug) DO NOTHING;
SELECT id, slug FROM cursos ORDER BY id;
```

Sustituye 7 y 1 por los ID reales del alumno de prueba y del curso. Esta alta solo crea un permiso nuevo de una hora. No modifica permisos existentes. Los pagos aún no emiten altas automáticas.

```sql
INSERT INTO derechos_curso(estudiante_id, curso_id, estado, vence_en)
VALUES (7, 1, 'ACTIVO', CURRENT_TIMESTAMP + INTERVAL '1 hour')
ON CONFLICT DO NOTHING;
\q
```

Consulta el resultado desde el contenedor de Comunidad sin mostrar el token. Cambia los dos números por los mismos ID del paso anterior.

```powershell
cd ../ComunidadService
docker compose -f compose.yaml -f compose.auth.yaml -f compose.derechos.yaml exec comunidadservice python -m scripts.consultar_derecho 7 1
```

Captura la respuesta JSON. Con ACTIVO, entra como ese alumno en http://localhost:4200/comunidad/cursos/1 cambiando el número por el ID del curso. Intenta publicar o editar tu reseña. Otro estudiante sin permiso debe recibir 403. Para probar la revocación en el registro de laboratorio, en psql ejecuta:

```sql
UPDATE derechos_curso SET estado='REVOCADO' WHERE estudiante_id=7 AND curso_id=1;
```

Repite la consulta. Si no hay fila, se devuelve INEXISTENTE. Una fila PENDIENTE, REVOCADO o vencida no autoriza la escritura. Si la credencial está mal configurada o Catálogo no responde, Comunidad devuelve 503. El modo simulado se conserva como opción separada de laboratorio.

### 6. Prueba real de 60 segundos
Desde ComunidadService con .env configurado y Docker activo, sin necesidad de iniciar el worker:

```powershell
docker compose --profile eventos build prueba-ttl
docker compose --profile eventos up -d --wait comunidad-rabbitmq
docker compose --profile eventos run --rm prueba-ttl
```

Captura la salida real del último comando. Debe mostrar la misma cola, cero consumidores, un mensaje inicialmente y a los 55 segundos y cero mensajes desde los 61 segundos, con reintentos hasta aproximadamente 90 segundos. El script verifica el conteo antes de cerrar la conexión. Al finalizar se elimina la cola exclusiva. No cambia la cola de eventos ni la de reintentos. Si deseas ver la cola, abre http://localhost:15672 durante la prueba.

El ejercicio demuestra expiración por TTL en RabbitMQ. El enunciado original pide retención por segmentos de un topic de Kafka. Confirma que el docente acepte esta alternativa.

## Alcance de las comprobaciones

Se ejecutaron cinco pruebas aisladas con python -m scripts.verificar_integracion desde ComunidadService. Se utilizaron las dependencias de autorización reales de la aplicación, una aplicación FastAPI mínima, JWT de prueba firmados con RSA, un servidor JWKS local y un canal AMQP simulado. Para repetirlas en Python instala requirements-dev.txt en un entorno virtual. Se añadió una ejecución con RabbitMQ real al flujo Comunidad de GitHub Actions. No se ejecutaron aquí Docker, Spring, la compilación de Angular, la prueba contra el broker real ni la suite completa. Las salidas esperadas de esta guía no son capturas de ejecución.

Para permisos, se comprobó el cliente real de Comunidad con HTTP local y la consulta SQL en SQLite. Las pruebas de Spring con PostgreSQL se encuentran en DerechosTest.java y en el flujo de GitHub Actions «Derechos de curso». No se ejecutaron en este entorno.
