package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.categoria.CategoriaCreateRequest;
import com.aulabreve.catalogo.dto.categoria.CategoriaUpdateRequest;
import com.aulabreve.catalogo.dto.etiqueta.EtiquetaCreateRequest;

import com.aulabreve.catalogo.dto.curso.CursoCreateRequest;
import com.aulabreve.catalogo.dto.curso.CursoResponse;

import com.aulabreve.catalogo.enums.EstadoVersion;
import com.aulabreve.catalogo.enums.NivelCurso;

import com.aulabreve.catalogo.repository.CursoRepository;
import com.aulabreve.catalogo.repository.CursoVersionRepository;
import com.aulabreve.catalogo.repository.PrecioCursoRepository;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class CursoServiceTest {

    @Autowired
    private CursoService cursoService;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private EtiquetaService etiquetaService;

    @Autowired
    private CursoRepository cursoRepository;

    @Autowired
    private CursoVersionRepository cursoVersionRepository;

    @Autowired
    private PrecioCursoRepository precioCursoRepository;


    // PRUEBA 1: CREAR CURSO COMPLETO

    @Test
    void debeCrearCursoConPrimeraVersionYPrecio() {

        Integer categoriaId = categoriaService.crear(
            new CategoriaCreateRequest(
                "Programacion Prueba Curso",
                "Cursos de programacion"
            )
        ).id();

        Integer etiquetaId = etiquetaService.crear(
            new EtiquetaCreateRequest(
                "Java Prueba Curso"
            )
        ).id();

        CursoCreateRequest request = new CursoCreateRequest(

            categoriaId,
            "Java Desde Cero Prueba",
            "Curso introductorio de Java",
            NivelCurso.BASICO,
            null,
            new BigDecimal("49.90"),
            List.of(etiquetaId)
        );

        CursoResponse creado = cursoService.crear(request);

        assertThat(creado.id()).isNotNull();

        assertThat(creado.versionId()).isNotNull();

        assertThat(creado.numeroVersion()).isEqualTo(1);

        assertThat(creado.estado())
            .isEqualTo(EstadoVersion.BORRADOR);

        assertThat(creado.slug())
            .isEqualTo("java-desde-cero-prueba");

        assertThat(creado.precio())
            .isEqualByComparingTo("49.90");

        assertThat(creado.moneda()).isEqualTo("PEN");

        assertThat(creado.etiquetaIds())
            .containsExactly(etiquetaId);


        // VERIFICAR REGISTROS EN POSTGRESQL

        assertThat(
            cursoRepository.findById(creado.id())
        ).isPresent();

        assertThat(
            cursoVersionRepository
                .findByCurso_IdAndNumeroVersion(
                    creado.id(),
                    1
                )
        ).isPresent();

        assertThat(
            precioCursoRepository
                .findByCursoVersion_Id(creado.versionId())
                .orElseThrow()
                .getMonto()
        ).isEqualByComparingTo("49.90");
    }


    // PRUEBA 2: RECHAZAR CATEGORIA INEXISTENTE

    @Test
    void debeRechazarCategoriaInexistente() {

        CursoCreateRequest request = new CursoCreateRequest(

            Integer.MAX_VALUE,
            "Curso Prueba Sin Categoria",
            "Descripcion de prueba",
            NivelCurso.BASICO,
            null,
            new BigDecimal("29.90"),
            List.of()
        );

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> cursoService.crear(request)
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.NOT_FOUND);
    }


    // PRUEBA 3: RECHAZAR CATEGORIA INACTIVA

    @Test
    void debeRechazarCategoriaInactiva() {

        Integer categoriaId = categoriaService.crear(
            new CategoriaCreateRequest(
                "Categoria Inactiva Prueba Curso",
                "Categoria de prueba"
            )
        ).id();

        categoriaService.actualizar(
            categoriaId,
            new CategoriaUpdateRequest(
                null,
                null,
                false
            )
        );

        CursoCreateRequest request = new CursoCreateRequest(

            categoriaId,
            "Curso Prueba Categoria Inactiva",
            "Descripcion de prueba",
            NivelCurso.BASICO,
            null,
            new BigDecimal("29.90"),
            List.of()
        );

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> cursoService.crear(request)
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }


    // PRUEBA 4: RECHAZAR ETIQUETA INEXISTENTE

    @Test
    void debeRechazarEtiquetaInexistente() {

        Integer categoriaId = categoriaService.crear(
            new CategoriaCreateRequest(
                "Categoria Prueba Etiqueta Invalida",
                "Categoria de prueba"
            )
        ).id();

        CursoCreateRequest request = new CursoCreateRequest(

            categoriaId,
            "Curso Prueba Etiqueta Invalida",
            "Descripcion de prueba",
            NivelCurso.BASICO,
            null,
            new BigDecimal("29.90"),
            List.of(Integer.MAX_VALUE)
        );

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> cursoService.crear(request)
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.NOT_FOUND);
    }


    // PRUEBA 5: RECHAZAR CURSO DUPLICADO

    @Test
    void debeRechazarCursoDuplicado() {

        Integer categoriaId = categoriaService.crear(
            new CategoriaCreateRequest(
                "Categoria Prueba Curso Duplicado",
                "Categoria de prueba"
            )
        ).id();

        CursoCreateRequest request = new CursoCreateRequest(

            categoriaId,
            "Spring Boot Prueba Duplicado",
            "Descripcion de prueba",
            NivelCurso.INTERMEDIO,
            null,
            new BigDecimal("79.90"),
            List.of()
        );

        cursoService.crear(request);

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> cursoService.crear(request)
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }
}
