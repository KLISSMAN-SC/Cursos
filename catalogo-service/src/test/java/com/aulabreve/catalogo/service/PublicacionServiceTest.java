package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.categoria.CategoriaCreateRequest;
import com.aulabreve.catalogo.dto.categoria.CategoriaUpdateRequest;

import com.aulabreve.catalogo.dto.curso.CursoCreateRequest;
import com.aulabreve.catalogo.dto.curso.CursoResponse;
import com.aulabreve.catalogo.dto.curso.PrecioUpdateRequest;

import com.aulabreve.catalogo.dto.modulo.ModuloCreateRequest;
import com.aulabreve.catalogo.dto.modulo.ModuloResponse;

import com.aulabreve.catalogo.dto.leccion.LeccionCreateRequest;

import com.aulabreve.catalogo.enums.EstadoVersion;
import com.aulabreve.catalogo.enums.NivelCurso;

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
class PublicacionServiceTest {

    @Autowired
    private PublicacionService publicacionService;

    @Autowired
    private CursoService cursoService;

    @Autowired
    private CursoPublicoService cursoPublicoService;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private ModuloService moduloService;

    @Autowired
    private LeccionService leccionService;

    @Autowired
    private CursoVersionRepository cursoVersionRepository;

    @Autowired
    private PrecioCursoRepository precioCursoRepository;


    // PRUEBA 1: PUBLICAR CURSO COMPLETO

    @Test
    void debePublicarCursoCompleto() {

        CursoResponse curso =
            crearCurso("Publicacion Exitosa");

        completarContenido(curso);

        CursoResponse publicado =
            publicacionService.publicar(curso.id());

        assertThat(publicado.estado())
            .isEqualTo(EstadoVersion.PUBLICADA);

        assertThat(
            cursoVersionRepository
                .findById(publicado.versionId())
                .orElseThrow()
                .getPublicadoEn()
        ).isNotNull();

        CursoResponse publico =
            cursoPublicoService.obtener(curso.id());

        assertThat(publico.id())
            .isEqualTo(curso.id());

        assertThat(publico.estado())
            .isEqualTo(EstadoVersion.PUBLICADA);

        assertThat(publico.precio())
            .isEqualByComparingTo("49.90");
    }


    // PRUEBA 2: RECHAZAR CURSO SIN MODULOS

    @Test
    void debeRechazarCursoSinModulos() {

        CursoResponse curso =
            crearCurso("Publicacion Sin Modulos");

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> publicacionService.publicar(
                curso.id()
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 3: RECHAZAR MODULO SIN LECCIONES

    @Test
    void debeRechazarModuloSinLecciones() {

        CursoResponse curso =
            crearCurso("Publicacion Modulo Vacio");

        completarContenido(curso);

        moduloService.crear(

            curso.id(),
            curso.versionId(),

            new ModuloCreateRequest(
                "Modulo sin lecciones",
                "Modulo incompleto",
                2
            )
        );

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> publicacionService.publicar(
                curso.id()
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 4: RECHAZAR CURSO SIN DESCRIPCION

    @Test
    void debeRechazarCursoSinDescripcion() {

        CursoResponse curso = crearCurso(
            "Publicacion Sin Descripcion",
            null
        );

        completarContenido(curso);

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> publicacionService.publicar(
                curso.id()
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 5: RECHAZAR CATEGORIA INACTIVA

    @Test
    void debeRechazarCategoriaInactiva() {

        CursoResponse curso =
            crearCurso("Publicacion Categoria Inactiva");

        completarContenido(curso);

        categoriaService.actualizar(

            curso.categoriaId(),

            new CategoriaUpdateRequest(
                null,
                null,
                false
            )
        );

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> publicacionService.publicar(
                curso.id()
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 6: RECHAZAR VERSION SIN PRECIO

    @Test
    void debeRechazarVersionSinPrecio() {

        CursoResponse curso =
            crearCurso("Publicacion Sin Precio");

        completarContenido(curso);

        var precio = precioCursoRepository
            .findByCursoVersion_Id(curso.versionId())
            .orElseThrow();

        precioCursoRepository.delete(precio);

        precioCursoRepository.flush();

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> publicacionService.publicar(
                curso.id()
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 7: PUBLICAR NUEVA VERSION

    @Test
    void debeRetirarAnteriorYPublicarNuevaVersion() {

        CursoResponse primera =
            crearCurso("Publicacion Nueva Version");

        completarContenido(primera);

        publicacionService.publicar(primera.id());


        // CREAR VERSION 2

        CursoResponse segunda =
            cursoService.crearVersion(primera.id());

        completarContenido(segunda);

        cursoService.actualizarPrecio(

            segunda.id(),
            segunda.versionId(),

            new PrecioUpdateRequest(
                new BigDecimal("79.90")
            )
        );


        // PUBLICAR VERSION 2

        CursoResponse publicada =
            publicacionService.publicar(segunda.id());

        assertThat(publicada.numeroVersion())
            .isEqualTo(2);

        assertThat(publicada.estado())
            .isEqualTo(EstadoVersion.PUBLICADA);

        assertThat(publicada.precio())
            .isEqualByComparingTo("79.90");


        // VERIFICAR VERSION ANTERIOR

        var anterior = cursoVersionRepository
            .findById(primera.versionId())
            .orElseThrow();

        assertThat(anterior.getEstado())
            .isEqualTo(EstadoVersion.RETIRADA);

        assertThat(anterior.getPublicadoEn())
            .isNotNull();

        assertThat(
            precioCursoRepository
                .findByCursoVersion_Id(
                    primera.versionId()
                )
                .orElseThrow()
                .getMonto()
        ).isEqualByComparingTo("49.90");


        // VERIFICAR CATALOGO PUBLICO

        assertThat(
            cursoPublicoService
                .obtener(primera.id())
                .versionId()
        ).isEqualTo(segunda.versionId());


        // VERIFICAR UNA SOLA VERSION PUBLICADA

        assertThat(
            cursoVersionRepository
                .findByCurso_IdAndEstado(
                    primera.id(),
                    EstadoVersion.PUBLICADA
                )
        ).hasSize(1);


        // VERIFICAR CONTENIDO ANTERIOR

        assertThat(
            moduloService.listar(
                primera.id(),
                primera.versionId()
            )
        ).hasSize(1);
    }


    // PRUEBA 8: CONSERVAR PUBLICACION SI EL BORRADOR ES INCOMPLETO

    @Test
    void debeConservarVersionPublicadaSiNuevaEsIncompleta() {

        CursoResponse primera =
            crearCurso("Publicacion Nueva Incompleta");

        completarContenido(primera);

        publicacionService.publicar(primera.id());

        CursoResponse segunda =
            cursoService.crearVersion(primera.id());

        // LA SEGUNDA VERSION TODAVIA NO TIENE MODULOS

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> publicacionService.publicar(
                segunda.id()
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);

        assertThat(
            cursoVersionRepository
                .findById(primera.versionId())
                .orElseThrow()
                .getEstado()
        ).isEqualTo(EstadoVersion.PUBLICADA);

        assertThat(
            cursoVersionRepository
                .findById(segunda.versionId())
                .orElseThrow()
                .getEstado()
        ).isEqualTo(EstadoVersion.BORRADOR);
    }


    // PRUEBA 9: DESPUBLICAR CURSO Y CONSERVAR BORRADOR

    @Test
    void debeDespublicarCursoYConservarBorrador() {

        CursoResponse primera =
            crearCurso("Despublicacion Exitosa");

        completarContenido(primera);

        publicacionService.publicar(primera.id());

        CursoResponse segunda =
            cursoService.crearVersion(primera.id());

        publicacionService.despublicar(primera.id());

        assertThat(
            cursoVersionRepository
                .findById(primera.versionId())
                .orElseThrow()
                .getEstado()
        ).isEqualTo(EstadoVersion.RETIRADA);

        assertThat(
            cursoVersionRepository
                .findById(segunda.versionId())
                .orElseThrow()
                .getEstado()
        ).isEqualTo(EstadoVersion.BORRADOR);


        // VERIFICAR QUE YA NO ES PUBLICO

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> cursoPublicoService.obtener(
                primera.id()
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.NOT_FOUND);
    }


    // PRUEBA 10: RECHAZAR DESPUBLICACION DE BORRADOR

    @Test
    void debeRechazarDespublicacionSinVersionPublicada() {

        CursoResponse curso =
            crearCurso("Despublicacion Borrador");

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> publicacionService.despublicar(
                curso.id()
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 11: RECHAZAR PUBLICACION DIRECTA DE VERSION RETIRADA

    @Test
    void debeRechazarPublicacionDeVersionRetirada() {

        CursoResponse curso =
            crearCurso("Republicacion Retirada");

        completarContenido(curso);

        publicacionService.publicar(curso.id());

        publicacionService.despublicar(curso.id());

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> publicacionService.publicar(
                curso.id()
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // METODOS AUXILIARES

    private CursoResponse crearCurso(String titulo) {

        return crearCurso(
            titulo,
            "Descripcion del curso para pruebas"
        );
    }


    private CursoResponse crearCurso(
            String titulo,
            String descripcion) {

        Integer categoriaId = categoriaService.crear(

            new CategoriaCreateRequest(
                "Categoria " + titulo,
                "Categoria de prueba"
            )

        ).id();

        return cursoService.crear(

            new CursoCreateRequest(
                categoriaId,
                titulo,
                descripcion,
                NivelCurso.BASICO,
                null,
                new BigDecimal("49.90"),
                List.of()
            )
        );
    }


    private void completarContenido(
            CursoResponse curso) {

        ModuloResponse modulo = moduloService.crear(

            curso.id(),
            curso.versionId(),

            new ModuloCreateRequest(
                "Modulo introductorio",
                "Contenido introductorio",
                1
            )
        );

        leccionService.crear(

            curso.id(),
            curso.versionId(),
            modulo.id(),

            new LeccionCreateRequest(
                "Primera leccion",
                "Contenido de la leccion",
                1,
                600
            )
        );
    }
}
