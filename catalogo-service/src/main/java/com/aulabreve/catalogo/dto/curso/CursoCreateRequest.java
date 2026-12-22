package com.aulabreve.catalogo.dto.curso;

import com.aulabreve.catalogo.enums.NivelCurso;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public record CursoCreateRequest(

    @NotNull(message = "La categoria es obligatoria")
    @Positive
    Integer categoriaId,

    @NotBlank(message = "El titulo es obligatorio")
    @Size(max = 150)
    String titulo,

    @Size(max = 5000)
    String descripcion,

    @NotNull(message = "El nivel es obligatorio")
    NivelCurso nivel,

    @Size(max = 500)
    String miniaturaUrl,

    @NotNull(message = "El precio es obligatorio")
    @DecimalMin(
        value = "0.01",
        message = "El precio debe ser mayor a cero"
    )
    @Digits(integer = 8, fraction = 2)
    BigDecimal precio,

    List<@NotNull @Positive Integer> etiquetaIds

) {
}
