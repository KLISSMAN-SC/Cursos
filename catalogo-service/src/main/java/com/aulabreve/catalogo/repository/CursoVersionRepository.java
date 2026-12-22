package com.aulabreve.catalogo.repository;

import com.aulabreve.catalogo.entity.CursoVersion;
import com.aulabreve.catalogo.enums.EstadoVersion;
import com.aulabreve.catalogo.enums.NivelCurso;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CursoVersionRepository
        extends JpaRepository<CursoVersion, Integer> {

    List<CursoVersion> findByCurso_IdOrderByNumeroVersionDesc(
        Integer cursoId
    );

    Optional<CursoVersion> findByCurso_IdAndNumeroVersion(
        Integer cursoId,
        Integer numeroVersion
    );

    Optional<CursoVersion> findFirstByCurso_IdOrderByNumeroVersionDesc(
        Integer cursoId
    );

    List<CursoVersion> findByCurso_IdAndEstado(
        Integer cursoId,
        EstadoVersion estado
    );

    Optional<CursoVersion> findByCurso_IdAndEstadoAndId(
        Integer cursoId,
        EstadoVersion estado,
        Integer id
    );

    Page<CursoVersion> findByEstado(
        EstadoVersion estado,
        Pageable pageable
    );

    Page<CursoVersion> findByEstadoAndNivel(
        EstadoVersion estado,
        NivelCurso nivel,
        Pageable pageable
    );

    Page<CursoVersion> findByEstadoAndTituloContainingIgnoreCase(
        EstadoVersion estado,
        String titulo,
        Pageable pageable
    );

    Page<CursoVersion> findByEstadoAndCurso_Categoria_Id(
        EstadoVersion estado,
        Integer categoriaId,
        Pageable pageable
    );

    boolean existsByCurso_IdAndEstado(
        Integer cursoId,
        EstadoVersion estado
    );

    @Query("""
        SELECT v FROM CursoVersion v
        WHERE v.numeroVersion = (
            SELECT MAX(v2.numeroVersion)
            FROM CursoVersion v2
            WHERE v2.curso.id = v.curso.id
        )
        ORDER BY v.curso.id ASC
        """)
    List<CursoVersion> findUltimasVersiones();
}
