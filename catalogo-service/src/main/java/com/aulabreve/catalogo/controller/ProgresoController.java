package com.aulabreve.catalogo.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/internal/progreso")
public class ProgresoController {
    private final JdbcTemplate jdbc;

    public ProgresoController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record Solicitud(String usuarioId, String cursoId, String leccionId) {}
    public record Leccion(String id, String titulo, int orden) {}
    public record Modulo(String id, String titulo, int orden, List<Leccion> lecciones) {}
    public record Curso(boolean autorizado, String cursoId, String titulo,
                        int versionCurso, List<Modulo> modulos) {}
    private record Fila(String titulo, int version, String modulo, String nombreModulo,
                        int ordenModulo, String leccion, String nombreLeccion, int ordenLeccion) {}

    private static final String ACCESO = """
        FROM derechos_curso d
        JOIN cursos c ON c.id=d.curso_id
        JOIN categorias cat ON cat.id=c.categoria_id AND cat.activo
        JOIN curso_versiones v ON v.curso_id=c.id AND v.estado='PUBLICADA'
        JOIN modulos m ON m.curso_version_id=v.id
        JOIN lecciones l ON l.modulo_id=m.id
        WHERE d.estudiante_id=? AND d.estado='ACTIVO'
          AND (d.vence_en IS NULL OR d.vence_en>CURRENT_TIMESTAMP)
        """;

    @GetMapping("/cursos")
    public List<String> cursos(@AuthenticationPrincipal Jwt jwt) {
        return jdbc.query("SELECT DISTINCT c.id " + ACCESO + " ORDER BY c.id",
                (rs, i) -> rs.getString(1), Long.parseLong(jwt.getSubject()));
    }

    @PostMapping("/autorizar")
    public Curso autorizar(@AuthenticationPrincipal Jwt jwt, @RequestBody Solicitud datos) {
        if (!jwt.getSubject().equals(datos.usuarioId())) throw denegado();
        int id;
        try {
            id = Integer.parseInt(datos.cursoId());
            if (id < 1 || !Integer.toString(id).equals(datos.cursoId())) throw denegado();
        } catch (NumberFormatException ex) {
            throw denegado();
        }
        List<Fila> filas = jdbc.query("""
            SELECT v.titulo,v.numero_version,m.id,m.titulo,m.orden,l.id,l.titulo,l.orden
            """ + ACCESO + " AND c.id=? ORDER BY m.orden,l.orden",
            (rs, i) -> new Fila(rs.getString(1), rs.getInt(2), rs.getString(3),
                rs.getString(4), rs.getInt(5), rs.getString(6), rs.getString(7), rs.getInt(8)),
            Long.parseLong(jwt.getSubject()), id);
        if (filas.isEmpty() || (datos.leccionId() != null &&
                filas.stream().noneMatch(f -> f.leccion().equals(datos.leccionId())))) {
            throw denegado();
        }
        var modulos = new LinkedHashMap<String, Modulo>();
        for (Fila f : filas) {
            Modulo modulo = modulos.computeIfAbsent(f.modulo(), k ->
                new Modulo(k, f.nombreModulo(), f.ordenModulo(), new ArrayList<>()));
            modulo.lecciones().add(new Leccion(f.leccion(), f.nombreLeccion(), f.ordenLeccion()));
        }
        Fila primera = filas.getFirst();
        return new Curso(true, datos.cursoId(), primera.titulo(), primera.version(),
                         List.copyOf(modulos.values()));
    }

    private ResponseStatusException denegado() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "Acceso no disponible");
    }
}
