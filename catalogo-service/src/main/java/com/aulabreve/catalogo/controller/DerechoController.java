package com.aulabreve.catalogo.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class DerechoController {
    private final JdbcTemplate jdbc;

    public DerechoController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Derecho(long estudiante_id, long curso_id, String estado) {}

    @GetMapping("/api/v1/derechos")
    public ResponseEntity<Derecho> consultar(
            @RequestParam("estudiante_id") long estudiante,
            @RequestParam("curso_id") long curso) {
        if (estudiante <= 0 || curso <= 0 || estudiante > 9007199254740991L
                || curso > 9007199254740991L) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Identificadores inválidos");
        }

        // El contrato de Comunidad representa un acceso vencido como REVOCADO.
        String estado = jdbc.queryForObject("""
                SELECT COALESCE((
                    SELECT CASE
                        WHEN estado = 'ACTIVO' AND vence_en <= CURRENT_TIMESTAMP THEN 'REVOCADO'
                        ELSE estado
                    END
                    FROM derechos_curso
                    WHERE estudiante_id = ? AND curso_id = ?
                ), 'INEXISTENTE')
                """, String.class, estudiante, curso);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new Derecho(estudiante, curso, estado));
    }
}
