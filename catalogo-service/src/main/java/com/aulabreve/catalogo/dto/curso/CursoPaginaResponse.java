package com.aulabreve.catalogo.dto.curso;

import java.util.List;

public record CursoPaginaResponse(

    List<CursoResponse> content,
    int page,
    int size,
    long totalElements,
    int totalPages,
    boolean first,
    boolean last

) {
}
