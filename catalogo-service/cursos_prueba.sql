BEGIN;
CREATE TEMP TABLE muestra (
    slug text PRIMARY KEY, titulo text, nivel text, precio numeric, descripcion text
);
INSERT INTO muestra VALUES
('aula2-lab-jwt-v1','Seguridad con JWT','BASICO',39.90,'Practica la validación de identidad y permisos en AulaBreve.'),
('aula2-lab-gateway-v1','API Gateway con Nginx','INTERMEDIO',49.90,'Sigue una petición desde Angular hasta el microservicio.'),
('aula2-lab-rabbit-v1','Mensajería con RabbitMQ','BASICO',39.90,'Explora colas, consumidores y la expiración de mensajes.');
CREATE TEMP TABLE temario (
    slug text, orden integer, modulo text, primera text, segunda text,
    PRIMARY KEY (slug,orden)
);
INSERT INTO temario VALUES
('aula2-lab-jwt-v1',1,'Inicio de sesión','Identificar el emisor del token','Distinguir el token de acceso del ID token'),
('aula2-lab-jwt-v1',2,'Permisos','Verificar la audiencia y la vigencia','Comparar las respuestas 401 y 403'),
('aula2-lab-gateway-v1',1,'Rutas de la API','Reconocer el prefijo de Comunidad','Seguir la ruta hasta FastAPI'),
('aula2-lab-gateway-v1',2,'Acceso protegido','Reenviar la cabecera Authorization','Comprobar una solicitud sin sesión'),
('aula2-lab-rabbit-v1',1,'Publicación de mensajes','Declarar una cola de prueba','Publicar y consultar el conteo'),
('aula2-lab-rabbit-v1',2,'Retención de un minuto','Configurar el TTL de 60000 ms','Verificar la expiración sin consumidores');

INSERT INTO categorias (nombre,slug) VALUES ('AulaBreve · Laboratorio Aula2','aula2-demo-cursos-v1')
ON CONFLICT (slug) DO NOTHING;

INSERT INTO cursos (categoria_id,slug)
SELECT cat.id, x.slug FROM muestra x CROSS JOIN categorias cat
WHERE cat.slug='aula2-demo-cursos-v1' AND cat.nombre='AulaBreve · Laboratorio Aula2' AND cat.activo
ORDER BY x.slug
ON CONFLICT (slug) DO NOTHING;

CREATE TEMP TABLE elegidos AS
SELECT c.id, x.* FROM muestra x JOIN cursos c ON c.slug=x.slug
JOIN categorias cat ON cat.id=c.categoria_id
WHERE cat.slug='aula2-demo-cursos-v1' AND cat.nombre='AulaBreve · Laboratorio Aula2' AND cat.activo;

INSERT INTO curso_versiones (curso_id,numero_version,titulo,descripcion,nivel,estado,publicado_en)
SELECT id,1,titulo,descripcion,nivel,'PUBLICADA',CURRENT_TIMESTAMP FROM elegidos WHERE true
ON CONFLICT (curso_id,numero_version) DO NOTHING;

CREATE TEMP TABLE publicadas AS
SELECT e.*, v.id AS vid FROM elegidos e JOIN curso_versiones v ON v.curso_id=e.id
WHERE v.numero_version=1 AND v.estado='PUBLICADA' AND v.titulo=e.titulo;

CREATE TEMP TABLE control (cantidad integer CHECK(cantidad=3));
INSERT INTO control SELECT count(*) FROM publicadas;
INSERT INTO precios_cursos (curso_version_id,monto,moneda)
SELECT vid,precio,'PEN' FROM publicadas WHERE true
ON CONFLICT (curso_version_id) DO NOTHING;
INSERT INTO modulos (curso_version_id,titulo,orden)
SELECT p.vid,t.modulo,t.orden FROM publicadas p JOIN temario t ON t.slug=p.slug WHERE true
ON CONFLICT (curso_version_id,orden) DO NOTHING;
INSERT INTO lecciones (modulo_id,titulo,orden)
SELECT m.id, CASE WHEN n.pos=1 THEN t.primera ELSE t.segunda END,n.pos
FROM publicadas p JOIN temario t ON t.slug=p.slug
JOIN modulos m ON m.curso_version_id=p.vid AND m.orden=t.orden
CROSS JOIN (SELECT 1 AS pos UNION ALL SELECT 2) n WHERE true
ON CONFLICT (modulo_id,orden) DO NOTHING;

INSERT INTO derechos_curso (estudiante_id,curso_id,estado)
SELECT :alumno,id,'ACTIVO' FROM publicadas WHERE true
ON CONFLICT (estudiante_id,curso_id) DO NOTHING;

SELECT p.id AS curso_id,p.titulo,d.estado,d.vence_en
FROM publicadas p JOIN derechos_curso d ON d.curso_id=p.id
WHERE d.estudiante_id=:alumno ORDER BY p.id;
COMMIT;
