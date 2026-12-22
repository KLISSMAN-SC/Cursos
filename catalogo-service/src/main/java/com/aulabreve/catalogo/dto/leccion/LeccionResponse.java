package com.aulabreve.catalogo.dto.leccion;

import java.time.Instant;

public record LeccionResponse(

    Integer id,
    Integer cursoId,
    Integer versionId,
    Integer moduloId,
    String titulo,
    String descripcion,
    Integer orden,
    Integer duracionSegundos,
    Instant creadoEn,
    Instant actualizadoEn

) {
}
