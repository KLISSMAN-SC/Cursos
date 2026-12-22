package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.categoria.CategoriaCreateRequest;
import com.aulabreve.catalogo.dto.categoria.CategoriaUpdateRequest;

import com.aulabreve.catalogo.dto.etiqueta.EtiquetaCreateRequest;

import com.aulabreve.catalogo.dto.curso.CursoCreateRequest;
import com.aulabreve.catalogo.dto.curso.CursoPaginaResponse;
import com.aulabreve.catalogo.dto.curso.CursoResponse;

import com.aulabreve.catalogo.entity.CursoVersion;

import com.aulabreve.catalogo.enums.EstadoVersion;
import com.aulabreve.catalogo.enums.NivelCurso;

import com.aulabreve.catalogo.repository.CursoVersionRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class CursoPublicoServiceTest {

    @Autowired
    private CursoPublicoService cursoPublicoService;

    @Autowired
    private CursoService cursoService;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private EtiquetaService etiquetaService;

    @Autowired
    private CursoVersionRepository cursoVersionRepository;


    // PRUEBA 1: MOSTRAR SOLO VERSIONES PUBLICADAS

    @Test
    void debeMostrarSoloCursosPublicados() {

        Integer categoriaId =
            crearCategoria("Visibilidad");

        CursoResponse publicado = crearCurso(
            categoriaId,
            "Java Publicado Visibilidad",
            NivelCurso.BASICO,
            "49.90",
            List.of()
        );

        cambiarEstado(
            publicado.versionId(),
            EstadoVersion.PUBLICADA
        );

        // Crear una nueva version en borrador

        cursoService.crearVersion(publicado.id());

        // Crear otro curso en borrador

        crearCurso(
            categoriaId,
            "Java Borrador Visibilidad",
            NivelCurso.BASICO,
            "39.90",
            List.of()
        );

        // Crear un curso retirado

        CursoResponse retirado = crearCurso(
            categoriaId,
            "Java Retirado Visibilidad",
            NivelCurso.BASICO,
            "29.90",
            List.of()
        );

        cambiarEstado(
            retirado.versionId(),
            EstadoVersion.RETIRADA
        );

        CursoPaginaResponse resultado =
            cursoPublicoService.listar(
                null,
                categoriaId,
                null,
                null,
                0,
                10,
                "publishedAt,desc"
            );

        assertThat(resultado.totalElements())
            .isEqualTo(1);

        assertThat(resultado.content())
            .extracting(CursoResponse::versionId)
            .containsExactly(publicado.versionId());
    }


    // PRUEBA 2: CONSULTAR DETALLE PUBLICADO

    @Test
    void debeObtenerDetalleDeCursoPublicado() {

        Integer categoriaId =
            crearCategoria("Detalle");

        CursoResponse curso = crearCurso(
            categoriaId,
            "Java Prueba Detalle Publico",
            NivelCurso.INTERMEDIO,
            "79.90",
            List.of()
        );

        cambiarEstado(
            curso.versionId(),
            EstadoVersion.PUBLICADA
        );

        CursoResponse detalle =
            cursoPublicoService.obtener(curso.id());

        assertThat(detalle.id())
            .isEqualTo(curso.id());

        assertThat(detalle.versionId())
            .isEqualTo(curso.versionId());

        assertThat(detalle.estado())
            .isEqualTo(EstadoVersion.PUBLICADA);

        assertThat(detalle.precio())
            .isEqualByComparingTo("79.90");
    }


    // PRUEBA 3: RECHAZAR DETALLE DE BORRADOR

    @Test
    void debeRechazarCursoNoPublicado() {

        Integer categoriaId =
            crearCategoria("Borrador");

        CursoResponse curso = crearCurso(
            categoriaId,
            "Java Prueba Detalle Borrador",
            NivelCurso.BASICO,
            "39.90",
            List.of()
        );

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> cursoPublicoService.obtener(curso.id())
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.NOT_FOUND);
    }


    // PRUEBA 4: COMBINAR FILTROS

    @Test
    void debeCombinarTodosLosFiltros() {

        Integer categoriaId =
            crearCategoria("Filtros");

        Integer etiquetaId = etiquetaService.crear(
            new EtiquetaCreateRequest(
                "Backend Filtro Publico"
            )
        ).id();

        CursoResponse esperado = crearCurso(
            categoriaId,
            "Java Backend Filtro Publico",
            NivelCurso.BASICO,
            "49.90",
            List.of(etiquetaId)
        );

        cambiarEstado(
            esperado.versionId(),
            EstadoVersion.PUBLICADA
        );

        CursoResponse otroNivel = crearCurso(
            categoriaId,
            "Java Avanzado Filtro Publico",
            NivelCurso.AVANZADO,
            "89.90",
            List.of(etiquetaId)
        );

        cambiarEstado(
            otroNivel.versionId(),
            EstadoVersion.PUBLICADA
        );

        CursoResponse sinEtiqueta = crearCurso(
            categoriaId,
            "Java Sin Etiqueta Filtro Publico",
            NivelCurso.BASICO,
            "59.90",
            List.of()
        );

        cambiarEstado(
            sinEtiqueta.versionId(),
            EstadoVersion.PUBLICADA
        );

        CursoResponse otroTitulo = crearCurso(
            categoriaId,
            "Python Backend Filtro Publico",
            NivelCurso.BASICO,
            "39.90",
            List.of(etiquetaId)
        );

        cambiarEstado(
            otroTitulo.versionId(),
            EstadoVersion.PUBLICADA
        );

        CursoPaginaResponse resultado =
            cursoPublicoService.listar(

                "JAVA",
                categoriaId,
                NivelCurso.BASICO,
                etiquetaId,
                0,
                10,
                "title,asc"
            );

        assertThat(resultado.totalElements())
            .isEqualTo(1);

        assertThat(resultado.content())
            .extracting(CursoResponse::id)
            .containsExactly(esperado.id());
    }


    // PRUEBA 5: PAGINACION Y ORDENAMIENTO

    @Test
    void debePaginarYOrdenarPorPrecio() {

        Integer categoriaId =
            crearCategoria("Paginacion");

        CursoResponse caro = crearCurso(
            categoriaId,
            "Curso Caro Paginacion Publica",
            NivelCurso.BASICO,
            "99.90",
            List.of()
        );

        CursoResponse barato = crearCurso(
            categoriaId,
            "Curso Barato Paginacion Publica",
            NivelCurso.BASICO,
            "29.90",
            List.of()
        );

        CursoResponse medio = crearCurso(
            categoriaId,
            "Curso Medio Paginacion Publica",
            NivelCurso.BASICO,
            "59.90",
            List.of()
        );

        cambiarEstado(
            caro.versionId(),
            EstadoVersion.PUBLICADA
        );

        cambiarEstado(
            barato.versionId(),
            EstadoVersion.PUBLICADA
        );

        cambiarEstado(
            medio.versionId(),
            EstadoVersion.PUBLICADA
        );


        // PRIMERA PAGINA

        CursoPaginaResponse primera =
            cursoPublicoService.listar(

                null,
                categoriaId,
                null,
                null,
                0,
                2,
                "price,asc"
            );

        assertThat(primera.totalElements())
            .isEqualTo(3);

        assertThat(primera.totalPages())
            .isEqualTo(2);

        assertThat(primera.content())
            .extracting(CursoResponse::id)
            .containsExactly(
                barato.id(),
                medio.id()
            );

        assertThat(primera.first()).isTrue();

        assertThat(primera.last()).isFalse();


        // SEGUNDA PAGINA

        CursoPaginaResponse segunda =
            cursoPublicoService.listar(

                null,
                categoriaId,
                null,
                null,
                1,
                2,
                "price,asc"
            );

        assertThat(segunda.content())
            .extracting(CursoResponse::id)
            .containsExactly(caro.id());

        assertThat(segunda.first()).isFalse();

        assertThat(segunda.last()).isTrue();
    }


    // PRUEBA 6: RECHAZAR PAGINACION INVALIDA

    @Test
    void debeRechazarPaginacionInvalida() {

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> cursoPublicoService.listar(

                null,
                null,
                null,
                null,
                0,
                100,
                "price,asc"
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }


    // PRUEBA 7: OCULTAR CATEGORIAS INACTIVAS

    @Test
    void debeOcultarCursosDeCategoriaInactiva() {

        Integer categoriaId =
            crearCategoria("Categoria Inactiva");

        CursoResponse curso = crearCurso(
            categoriaId,
            "Curso Categoria Inactiva Publica",
            NivelCurso.BASICO,
            "49.90",
            List.of()
        );

        cambiarEstado(
            curso.versionId(),
            EstadoVersion.PUBLICADA
        );

        categoriaService.actualizar(

            categoriaId,

            new CategoriaUpdateRequest(
                null,
                null,
                false
            )
        );

        CursoPaginaResponse resultado =
            cursoPublicoService.listar(

                null,
                categoriaId,
                null,
                null,
                0,
                10,
                "publishedAt,desc"
            );

        assertThat(resultado.totalElements())
            .isZero();

        assertThat(resultado.content())
            .isEmpty();

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> cursoPublicoService.obtener(curso.id())
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.NOT_FOUND);
    }


    // METODOS AUXILIARES

    private Integer crearCategoria(String nombre) {

        return categoriaService.crear(

            new CategoriaCreateRequest(
                "Categoria Publica Prueba " + nombre,
                "Categoria para pruebas publicas"
            )

        ).id();
    }


    private CursoResponse crearCurso(

            Integer categoriaId,
            String titulo,
            NivelCurso nivel,
            String precio,
            List<Integer> etiquetas) {

        return cursoService.crear(

            new CursoCreateRequest(
                categoriaId,
                titulo,
                "Descripcion para pruebas",
                nivel,
                null,
                new BigDecimal(precio),
                etiquetas
            )
        );
    }


    private void cambiarEstado(
            Integer versionId,
            EstadoVersion estado) {

        CursoVersion version = cursoVersionRepository
            .findById(versionId)
            .orElseThrow();

        version.setEstado(estado);

        version.setPublicadoEn(
            estado == EstadoVersion.BORRADOR
                ? null
                : Instant.now()
        );

        cursoVersionRepository.saveAndFlush(version);
    }
}
