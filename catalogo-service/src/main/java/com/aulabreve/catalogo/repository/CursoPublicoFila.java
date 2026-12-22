package com.aulabreve.catalogo.repository;

import com.aulabreve.catalogo.entity.CursoVersion;
import com.aulabreve.catalogo.entity.PrecioCurso;

public record CursoPublicoFila(

    CursoVersion version,
    PrecioCurso precio

) {
}
