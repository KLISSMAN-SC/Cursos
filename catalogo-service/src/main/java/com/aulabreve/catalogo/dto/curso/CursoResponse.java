package com.aulabreve.catalogo.dto.curso;

import com.aulabreve.catalogo.enums.EstadoVersion;
import com.aulabreve.catalogo.enums.NivelCurso;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CursoResponse(

    Integer id,
    Integer versionId,
    Integer numeroVersion,
    Integer categoriaId,
    String slug,
    String titulo,
    String descripcion,
    NivelCurso nivel,
    String miniaturaUrl,
    EstadoVersion estado,
    BigDecimal precio,
    String moneda,
    List<Integer> etiquetaIds,
    Instant creadoEn

) {
}
