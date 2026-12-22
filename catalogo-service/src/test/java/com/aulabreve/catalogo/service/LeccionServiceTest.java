package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.categoria.CategoriaCreateRequest;

import com.aulabreve.catalogo.dto.curso.CursoCreateRequest;
import com.aulabreve.catalogo.dto.curso.CursoResponse;

import com.aulabreve.catalogo.dto.modulo.ModuloCreateRequest;
import com.aulabreve.catalogo.dto.modulo.ModuloResponse;

import com.aulabreve.catalogo.dto.leccion.LeccionCreateRequest;
import com.aulabreve.catalogo.dto.leccion.LeccionUpdateRequest;
import com.aulabreve.catalogo.dto.leccion.LeccionResponse;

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
class LeccionServiceTest {

    @Autowired
    private LeccionService leccionService;

    @Autowired
    private ModuloService moduloService;

    @Autowired
    private CursoService cursoService;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private CursoVersionRepository cursoVersionRepository;


    // PRUEBA 1: CREAR Y CONSULTAR LECCION

    @Test
    void debeCrearYConsultarLeccion() {

        CursoResponse curso =
            crearCurso("Creacion Leccion");

        ModuloResponse modulo =
            crearModulo(curso, "Introduccion", 1);

        LeccionResponse leccion = leccionService.crear(

            curso.id(),
            curso.versionId(),
            modulo.id(),

            new LeccionCreateRequest(
                "Instalacion de Java",
                "Descripcion introductoria",
                1,
                null
            )
        );

        assertThat(leccion.id()).isNotNull();

        assertThat(leccion.cursoId())
            .isEqualTo(curso.id());

        assertThat(leccion.versionId())
            .isEqualTo(curso.versionId());

        assertThat(leccion.moduloId())
            .isEqualTo(modulo.id());

        assertThat(leccion.orden())
            .isEqualTo(1);

        assertThat(leccion.duracionSegundos())
            .isZero();

        LeccionResponse consultada =
            leccionService.obtener(
                curso.id(),
                curso.versionId(),
                modulo.id(),
                leccion.id()
            );

        assertThat(consultada.titulo())
            .isEqualTo("Instalacion de Java");
    }


    // PRUEBA 2: LISTAR LECCIONES ORDENADAS

    @Test
    void debeListarLeccionesOrdenadasPorModulo() {

        CursoResponse curso =
            crearCurso("Orden Lecciones");

        ModuloResponse modulo =
            crearModulo(curso, "Modulo Uno", 1);

        ModuloResponse otroModulo =
            crearModulo(curso, "Modulo Dos", 2);

        crearLeccion(
            curso, modulo, "Leccion Tres", 3
        );

        crearLeccion(
            curso, modulo, "Leccion Uno", 1
        );

        crearLeccion(
            curso, modulo, "Leccion Dos", 2
        );

        // EL ORDEN 1 TAMBIEN ES VALIDO EN OTRO MODULO

        crearLeccion(
            curso, otroModulo, "Otra Leccion", 1
        );

        List<LeccionResponse> lecciones =
            leccionService.listar(
                curso.id(),
                curso.versionId(),
                modulo.id()
            );

        assertThat(lecciones)
            .extracting(LeccionResponse::orden)
            .containsExactly(1, 2, 3);

        assertThat(lecciones)
            .extracting(LeccionResponse::moduloId)
            .containsOnly(modulo.id());
    }


    // PRUEBA 3: ACTUALIZAR LECCION

    @Test
    void debeActualizarLeccion() {

        CursoResponse curso =
            crearCurso("Edicion Leccion");

        ModuloResponse modulo =
            crearModulo(curso, "Modulo Inicial", 1);

        LeccionResponse leccion =
            crearLeccion(
                curso, modulo, "Leccion Inicial", 1
            );

        LeccionResponse actualizada =
            leccionService.actualizar(

                curso.id(),
                curso.versionId(),
                modulo.id(),
                leccion.id(),

                new LeccionUpdateRequest(
                    "Leccion Actualizada",
                    "Descripcion actualizada",
                    2,
                    900
                )
            );

        assertThat(actualizada.titulo())
            .isEqualTo("Leccion Actualizada");

        assertThat(actualizada.descripcion())
            .isEqualTo("Descripcion actualizada");

        assertThat(actualizada.orden())
            .isEqualTo(2);

        assertThat(actualizada.duracionSegundos())
            .isEqualTo(900);
    }


    // PRUEBA 4: RECHAZAR ORDEN DUPLICADO

    @Test
    void debeRechazarOrdenDuplicado() {

        CursoResponse curso =
            crearCurso("Orden Duplicado Leccion");

        ModuloResponse modulo =
            crearModulo(curso, "Modulo Uno", 1);

        crearLeccion(
            curso, modulo, "Leccion Uno", 1
        );

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> crearLeccion(
                curso,
                modulo,
                "Leccion Duplicada",
                1
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 5: RECHAZAR CAMBIO A ORDEN OCUPADO

    @Test
    void debeRechazarCambioAOrdenOcupado() {

        CursoResponse curso =
            crearCurso("Cambiar Orden Leccion");

        ModuloResponse modulo =
            crearModulo(curso, "Modulo Uno", 1);

        LeccionResponse primera =
            crearLeccion(
                curso, modulo, "Leccion Uno", 1
            );

        crearLeccion(
            curso, modulo, "Leccion Dos", 2
        );

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> leccionService.actualizar(

                curso.id(),
                curso.versionId(),
                modulo.id(),
                primera.id(),

                new LeccionUpdateRequest(
                    null,
                    null,
                    2,
                    null
                )
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 6: PROTEGER VERSION PUBLICADA

    @Test
    void debeRechazarCreacionEnVersionPublicada() {

        CursoResponse curso =
            crearCurso("Leccion Version Publicada");

        ModuloResponse modulo =
            crearModulo(curso, "Modulo Uno", 1);

        cambiarEstado(
            curso.versionId(),
            EstadoVersion.PUBLICADA
        );

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> crearLeccion(
                curso,
                modulo,
                "Leccion No Permitida",
                1
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 7: PROTEGER VERSION RETIRADA

    @Test
    void debeRechazarEdicionEnVersionRetirada() {

        CursoResponse curso =
            crearCurso("Leccion Version Retirada");

        ModuloResponse modulo =
            crearModulo(curso, "Modulo Uno", 1);

        LeccionResponse leccion =
            crearLeccion(
                curso, modulo, "Leccion Original", 1
            );

        cambiarEstado(
            curso.versionId(),
            EstadoVersion.RETIRADA
        );

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> leccionService.actualizar(

                curso.id(),
                curso.versionId(),
                modulo.id(),
                leccion.id(),

                new LeccionUpdateRequest(
                    "Titulo No Permitido",
                    null,
                    null,
                    null
                )
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 8: RECHAZAR LECCION DE OTRO MODULO

    @Test
    void debeRechazarLeccionDeOtroModulo() {

        CursoResponse curso =
            crearCurso("Leccion Modulo Ajeno");

        ModuloResponse moduloUno =
            crearModulo(curso, "Modulo Uno", 1);

        ModuloResponse moduloDos =
            crearModulo(curso, "Modulo Dos", 2);

        LeccionResponse leccion =
            crearLeccion(
                curso, moduloDos, "Leccion Ajena", 1
            );

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> leccionService.obtener(

                curso.id(),
                curso.versionId(),
                moduloUno.id(),
                leccion.id()
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.NOT_FOUND);
    }


    // PRUEBA 9: RECHAZAR MODULO DE OTRO CURSO

    @Test
    void debeRechazarModuloDeOtroCurso() {

        CursoResponse cursoUno =
            crearCurso("Leccion Curso Ajeno Uno");

        CursoResponse cursoDos =
            crearCurso("Leccion Curso Ajeno Dos");

        ModuloResponse modulo =
            crearModulo(cursoDos, "Modulo Ajeno", 1);

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> leccionService.crear(

                cursoUno.id(),
                cursoUno.versionId(),
                modulo.id(),

                new LeccionCreateRequest(
                    "Leccion No Permitida",
                    "Descripcion",
                    1,
                    600
                )
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.NOT_FOUND);
    }


    // PRUEBA 10: RECHAZAR DURACION NEGATIVA

    @Test
    void debeRechazarDuracionNegativa() {

        CursoResponse curso =
            crearCurso("Duracion Invalida Leccion");

        ModuloResponse modulo =
            crearModulo(curso, "Modulo Uno", 1);

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> leccionService.crear(

                curso.id(),
                curso.versionId(),
                modulo.id(),

                new LeccionCreateRequest(
                    "Leccion Duracion Invalida",
                    "Descripcion",
                    1,
                    -100
                )
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }


    // METODOS AUXILIARES

    private CursoResponse crearCurso(String titulo) {

        Integer categoriaId = categoriaService.crear(

            new CategoriaCreateRequest(
                "Categoria " + titulo,
                "Categoria para pruebas de lecciones"
            )

        ).id();

        return cursoService.crear(

            new CursoCreateRequest(
                categoriaId,
                titulo,
                "Curso para pruebas de lecciones",
                NivelCurso.BASICO,
                null,
                new BigDecimal("49.90"),
                List.of()
            )
        );
    }


    private ModuloResponse crearModulo(
            CursoResponse curso,
            String titulo,
            Integer orden) {

        return moduloService.crear(

            curso.id(),
            curso.versionId(),

            new ModuloCreateRequest(
                titulo,
                "Modulo para pruebas",
                orden
            )
        );
    }


    private LeccionResponse crearLeccion(
            CursoResponse curso,
            ModuloResponse modulo,
            String titulo,
            Integer orden) {

        return leccionService.crear(

            curso.id(),
            curso.versionId(),
            modulo.id(),

            new LeccionCreateRequest(
                titulo,
                "Leccion para pruebas",
                orden,
                600
            )
        );
    }


    private void cambiarEstado(
            Integer versionId,
            EstadoVersion estado) {

        CursoVersion version =
            cursoVersionRepository.findById(versionId)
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
