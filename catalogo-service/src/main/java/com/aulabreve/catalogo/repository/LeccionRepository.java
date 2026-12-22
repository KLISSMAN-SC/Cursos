package com.aulabreve.catalogo.repository;

import com.aulabreve.catalogo.entity.Leccion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LeccionRepository
        extends JpaRepository<Leccion, Integer> {

    List<Leccion> findByModulo_IdOrderByOrdenAsc(
        Integer moduloId
    );

    boolean existsByModulo_IdAndOrden(
        Integer moduloId,
        Integer orden
    );

    long countByModulo_Id(
        Integer moduloId
    );

    long countByModulo_CursoVersion_Id(
        Integer cursoVersionId
    );
}
