package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.categoria.CategoriaCreateRequest;

import com.aulabreve.catalogo.dto.curso.CursoCreateRequest;
import com.aulabreve.catalogo.dto.curso.CursoResponse;

import com.aulabreve.catalogo.dto.modulo.ModuloCreateRequest;
import com.aulabreve.catalogo.dto.modulo.ModuloUpdateRequest;
import com.aulabreve.catalogo.dto.modulo.ModuloResponse;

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
class ModuloServiceTest {

    @Autowired
    private ModuloService moduloService;

    @Autowired
    private CursoService cursoService;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private CursoVersionRepository cursoVersionRepository;


    // PRUEBA 1: CREAR Y CONSULTAR MODULO

    @Test
    void debeCrearYConsultarModulo() {

        CursoResponse curso =
            crearCurso("Creacion Modulo");

        ModuloResponse modulo = moduloService.crear(

            curso.id(),
            curso.versionId(),

            new ModuloCreateRequest(
                "Introduccion",
                "Descripcion introductoria",
                1
            )
        );

        assertThat(modulo.id()).isNotNull();

        assertThat(modulo.cursoId())
            .isEqualTo(curso.id());

        assertThat(modulo.versionId())
            .isEqualTo(curso.versionId());

        assertThat(modulo.titulo())
            .isEqualTo("Introduccion");

        assertThat(modulo.orden()).isEqualTo(1);

        ModuloResponse consultado =
            moduloService.obtener(
                curso.id(),
                curso.versionId(),
                modulo.id()
            );

        assertThat(consultado.id())
            .isEqualTo(modulo.id());
    }


    // PRUEBA 2: LISTAR MODULOS ORDENADOS

    @Test
    void debeListarModulosOrdenados() {

        CursoResponse curso =
            crearCurso("Orden Modulo");

        crearModulo(curso, "Modulo Tres", 3);

        crearModulo(curso, "Modulo Uno", 1);

        crearModulo(curso, "Modulo Dos", 2);

        List<ModuloResponse> modulos =
            moduloService.listar(
                curso.id(),
                curso.versionId()
            );

        assertThat(modulos)
            .extracting(ModuloResponse::orden)
            .containsExactly(1, 2, 3);
    }


    // PRUEBA 3: ACTUALIZAR MODULO

    @Test
    void debeActualizarModulo() {

        CursoResponse curso =
            crearCurso("Edicion Modulo");

        ModuloResponse modulo =
            crearModulo(curso, "Modulo Inicial", 1);

        ModuloResponse actualizado =
            moduloService.actualizar(

                curso.id(),
                curso.versionId(),
                modulo.id(),

                new ModuloUpdateRequest(
                    "Modulo Actualizado",
                    "Descripcion actualizada",
                    2
                )
            );

        assertThat(actualizado.titulo())
            .isEqualTo("Modulo Actualizado");

        assertThat(actualizado.descripcion())
            .isEqualTo("Descripcion actualizada");

        assertThat(actualizado.orden())
            .isEqualTo(2);
    }


    // PRUEBA 4: RECHAZAR ORDEN DUPLICADO

    @Test
    void debeRechazarOrdenDuplicado() {

        CursoResponse curso =
            crearCurso("Orden Duplicado Modulo");

        crearModulo(curso, "Modulo Uno", 1);

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> crearModulo(
                curso,
                "Modulo Duplicado",
                1
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 5: RECHAZAR CAMBIO A ORDEN OCUPADO

    @Test
    void debeRechazarActualizacionAOrdenOcupado() {

        CursoResponse curso =
            crearCurso("Actualizar Orden Ocupado");

        ModuloResponse primero =
            crearModulo(curso, "Modulo Uno", 1);

        crearModulo(curso, "Modulo Dos", 2);

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> moduloService.actualizar(

                curso.id(),
                curso.versionId(),
                primero.id(),

                new ModuloUpdateRequest(
                    null,
                    null,
                    2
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
            crearCurso("Modulo Version Publicada");

        cambiarEstado(
            curso.versionId(),
            EstadoVersion.PUBLICADA
        );

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> crearModulo(
                curso,
                "Modulo No Permitido",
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
            crearCurso("Modulo Version Retirada");

        ModuloResponse modulo =
            crearModulo(curso, "Modulo Original", 1);

        cambiarEstado(
            curso.versionId(),
            EstadoVersion.RETIRADA
        );

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> moduloService.actualizar(

                curso.id(),
                curso.versionId(),
                modulo.id(),

                new ModuloUpdateRequest(
                    "Titulo No Permitido",
                    null,
                    null
                )
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 8: RECHAZAR MODULO DE OTRA VERSION

    @Test
    void debeRechazarModuloDeOtraVersion() {

        CursoResponse cursoUno =
            crearCurso("Modulo Ajeno Uno");

        CursoResponse cursoDos =
            crearCurso("Modulo Ajeno Dos");

        ModuloResponse modulo =
            crearModulo(cursoDos, "Modulo Ajeno", 1);

        ResponseStatusException error = assertThrows(

            ResponseStatusException.class,

            () -> moduloService.obtener(

                cursoUno.id(),
                cursoUno.versionId(),
                modulo.id()
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.NOT_FOUND);
    }


    // METODOS AUXILIARES

    private CursoResponse crearCurso(String titulo) {

        Integer categoriaId = categoriaService.crear(

            new CategoriaCreateRequest(
                "Categoria " + titulo,
                "Categoria para pruebas de modulos"
            )

        ).id();

        return cursoService.crear(

            new CursoCreateRequest(
                categoriaId,
                titulo,
                "Curso para pruebas de modulos",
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
                "Descripcion de prueba",
                orden
            )
        );
    }


    private void cambiarEstado(

            Integer versionId,
            EstadoVersion estado) {

        CursoVersion version =
            cursoVersionRepository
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
