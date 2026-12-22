package com.aulabreve.catalogo.repository;

import com.aulabreve.catalogo.entity.RecursoLeccion;
import com.aulabreve.catalogo.enums.TipoRecurso;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecursoLeccionRepository 
        extends JpaRepository<RecursoLeccion, Integer> {

    List<RecursoLeccion> findByLeccion_Id(
            Integer leccionId);

    List<RecursoLeccion> findByLeccion_IdAndTipo(
            Integer leccionId,
            TipoRecurso tipo);

    boolean existsByLeccion_IdAndTipo(
            Integer leccionId,
            TipoRecurso tipo);

    boolean existsByClaveAlmacenamiento(
            String claveAlmacenamiento);
}
