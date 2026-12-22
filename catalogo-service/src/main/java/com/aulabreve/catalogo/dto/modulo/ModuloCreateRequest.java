package com.aulabreve.catalogo.dto.modulo;

import jakarta.validation.constraints.*;

public record ModuloCreateRequest(

    @NotBlank(message = "El titulo es obligatorio")
    @Size(max = 150)
    String titulo,

    @Size(max = 5000)
    String descripcion,

    @NotNull(message = "El orden es obligatorio")
    @Positive(message = "El orden debe ser mayor a cero")
    Integer orden

) {
}
