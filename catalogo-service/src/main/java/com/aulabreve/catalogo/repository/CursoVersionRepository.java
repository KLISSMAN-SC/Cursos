package com.aulabreve.catalogo.repository;

import com.aulabreve.catalogo.entity.CursoVersion;
import com.aulabreve.catalogo.enums.EstadoVersion;
import com.aulabreve.catalogo.enums.NivelCurso;

import org.springframework.data.repository.query.Param;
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

    String FILTROS_PUBLICOS = """
        FROM CursoVersion v JOIN PrecioCurso p ON p.cursoVersion = v
        WHERE v.estado = :estado AND v.curso.categoria.activo = true
          AND lower(v.titulo) LIKE :patron ESCAPE '!'
          AND (:categoria = 0 OR v.curso.categoria.id = :categoria)
          AND v.nivel IN (:niveles)
          AND (:etiqueta = 0 OR EXISTS (
              SELECT e.id FROM Curso c JOIN c.etiquetas e
              WHERE c.id = v.curso.id AND e.id = :etiqueta
          ))
        """;

    @Query(value = "SELECT new com.aulabreve.catalogo.repository.CursoPublicoFila(v, p) "
        + FILTROS_PUBLICOS + """
        ORDER BY
            CASE WHEN :orden = 'title,asc' THEN lower(v.titulo) END ASC,
            CASE WHEN :orden = 'title,desc' THEN lower(v.titulo) END DESC,
            CASE WHEN :orden = 'price,asc' THEN p.monto END ASC,
            CASE WHEN :orden = 'price,desc' THEN p.monto END DESC,
            CASE WHEN :orden = 'publishedAt,asc' THEN v.publicadoEn END ASC,
            CASE WHEN :orden = 'publishedAt,desc' THEN v.publicadoEn END DESC,
            v.curso.id ASC
        """, countQuery = "SELECT count(v) " + FILTROS_PUBLICOS)
    Page<CursoPublicoFila> buscarPublicados(
        @Param("estado") EstadoVersion estado,
        @Param("patron") String patron,
        @Param("categoria") int categoria,
        @Param("niveles") List<NivelCurso> niveles,
        @Param("etiqueta") int etiqueta,
        @Param("orden") String orden,
        Pageable pageable
    );

    @Query("""
        SELECT new com.aulabreve.catalogo.repository.CursoPublicoFila(v, p)
        FROM CursoVersion v JOIN PrecioCurso p ON p.cursoVersion = v
        WHERE v.curso.id = :cursoId AND v.estado = :estado
          AND v.curso.categoria.activo = true
        """)
    Optional<CursoPublicoFila> buscarDetallePublicado(
        @Param("cursoId") Integer cursoId, @Param("estado") EstadoVersion estado
    );
}
