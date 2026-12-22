package com.aulabreve.catalogo.repository;

import com.aulabreve.catalogo.entity.Curso;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CursoRepository
        extends JpaRepository<Curso, Integer> {

    Optional<Curso> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Curso> findByCategoria_Id(
        Integer categoriaId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Curso c WHERE c.id = :id")
    Optional<Curso> findByIdParaActualizar(
        @Param("id") Integer id
    );
}
