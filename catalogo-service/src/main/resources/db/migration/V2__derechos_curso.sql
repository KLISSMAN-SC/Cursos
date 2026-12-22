-- El estudiante pertenece a Usuario. Catálogo solo conserva su identificador.
CREATE TABLE derechos_curso (
    estudiante_id BIGINT NOT NULL CHECK (estudiante_id BETWEEN 1 AND 9007199254740991),
    curso_id INTEGER NOT NULL REFERENCES cursos(id) ON DELETE CASCADE,
    estado VARCHAR(12) NOT NULL CHECK (estado IN ('ACTIVO', 'PENDIENTE', 'REVOCADO')),
    vence_en TIMESTAMPTZ,
    PRIMARY KEY (estudiante_id, curso_id)
);
CREATE INDEX idx_derechos_curso_curso ON derechos_curso(curso_id);
