package com.aulabreve.catalogo.repository;

import com.aulabreve.catalogo.entity.Modulo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ModuloRepository
        extends JpaRepository<Modulo, Integer> {

    List<Modulo> findByCursoVersion_IdOrderByOrdenAsc(
        Integer cursoVersionId
    );

    boolean existsByCursoVersion_IdAndOrden(
        Integer cursoVersionId,
        Integer orden
    );

    long countByCursoVersion_Id(
        Integer cursoVersionId
    );
}
