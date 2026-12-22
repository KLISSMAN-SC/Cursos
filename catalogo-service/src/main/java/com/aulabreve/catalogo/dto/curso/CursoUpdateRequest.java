package com.aulabreve.catalogo.dto.curso;

import com.aulabreve.catalogo.enums.NivelCurso;

import jakarta.validation.constraints.*;

import java.util.List;

public record CursoUpdateRequest(

    @Positive
    Integer categoriaId,

    @Size(max = 150)
    @Pattern(
        regexp = "(?s).*\\S.*",
        message = "El titulo no puede estar vacio"
    )
    String titulo,

    @Size(max = 5000)
    String descripcion,

    NivelCurso nivel,

    @Size(max = 500)
    String miniaturaUrl,

    List<@NotNull @Positive Integer> etiquetaIds

) {
}
