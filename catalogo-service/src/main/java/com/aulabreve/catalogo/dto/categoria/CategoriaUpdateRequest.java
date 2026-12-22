package com.aulabreve.catalogo.dto.categoria;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public record CategoriaUpdateRequest(

    @Size(max = 100)
    @Pattern(
        regexp = "(?s).*\\S.*",
        message = "El nombre no puede estar vacio"
    )
    String nombre,

    @Size(max = 2000)
    String descripcion,

    Boolean activo

) {
}
