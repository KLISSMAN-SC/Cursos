package com.aulabreve.catalogo.repository;

import com.aulabreve.catalogo.entity.PrecioCurso;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PrecioCursoRepository 
        extends JpaRepository<PrecioCurso, Integer> {

    Optional<PrecioCurso> findByCursoVersion_Id(
            Integer cursoVersionId);

    boolean existsByCursoVersion_Id(
            Integer cursoVersionId);
}
