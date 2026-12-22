package com.aulabreve.catalogo.dto.etiqueta;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EtiquetaUpdateRequest(

    @NotBlank(message = "El nombre es obligatorio")
    @Size(
        max = 50,
        message = "El nombre no puede superar 50 caracteres"
    )
    String nombre

) {
}
