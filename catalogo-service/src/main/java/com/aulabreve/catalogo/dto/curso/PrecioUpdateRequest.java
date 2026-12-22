package com.aulabreve.catalogo.dto.curso;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record PrecioUpdateRequest(

    @NotNull(message = "El precio es obligatorio")
    @DecimalMin(
        value = "0.01",
        message = "El precio debe ser mayor a cero"
    )
    @Digits(integer = 8, fraction = 2)
    BigDecimal precio

) {
}
