package com.aulabreve.catalogo.dto.categoria;

public record CategoriaResponse(

    Integer id,
    String nombre,
    String slug,
    String descripcion,
    boolean activo

) {
}
