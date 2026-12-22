package com.aulabreve.catalogo.dto.modulo;

import java.time.Instant;

public record ModuloResponse(

    Integer id,
    Integer cursoId,
    Integer versionId,
    String titulo,
    String descripcion,
    Integer orden,
    Instant creadoEn,
    Instant actualizadoEn

) {
}
