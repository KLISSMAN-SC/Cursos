package com.aulabreve.catalogo.dto.modulo;

import jakarta.validation.constraints.*;

public record ModuloUpdateRequest(

    @Size(max = 150)
    @Pattern(
        regexp = "(?s).*\\S.*",
        message = "El titulo no puede estar vacio"
    )
    String titulo,

    @Size(max = 5000)
    String descripcion,

    @Positive(message = "El orden debe ser mayor a cero")
    Integer orden

) {
}
