package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.categoria.CategoriaCreateRequest;
import com.aulabreve.catalogo.dto.etiqueta.EtiquetaCreateRequest;
import com.aulabreve.catalogo.dto.curso.*;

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
class CursoVersionServiceTest {

    @Autowired
    private CursoService cursoService;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private EtiquetaService etiquetaService;

    @Autowired
    private CursoVersionRepository cursoVersionRepository;


    // PRUEBA 1: CONSULTAR Y ACTUALIZAR CURSO

    @Test
    void debeConsultarYActualizarCurso() {

        CursoResponse curso =
            crearCursoPrueba("Curso Prueba Edicion");

        Integer nuevaCategoriaId = categoriaService.crear(
            new CategoriaCreateRequest(
                "Nueva Categoria Edicion",
                "Descripcion"
            )
        ).id();

        Integer etiquetaId = etiquetaService.crear(
            new EtiquetaCreateRequest(
                "Etiqueta Edicion"
            )
        ).id();

        CursoUpdateRequest request =
            new CursoUpdateRequest(
                nuevaCategoriaId,
                "Curso Actualizado",
                "Descripcion actualizada",
                NivelCurso.AVANZADO,
                null,
                List.of(etiquetaId)
            );

        CursoResponse actualizado =
            cursoService.actualizar(
                curso.id(),
                request
            );

        assertThat(actualizado.titulo())
            .isEqualTo("Curso Actualizado");

        assertThat(actualizado.nivel())
            .isEqualTo(NivelCurso.AVANZADO);

        assertThat(actualizado.categoriaId())
            .isEqualTo(nuevaCategoriaId);

        assertThat(actualizado.etiquetaIds())
            .containsExactly(etiquetaId);

        assertThat(actualizado.slug())
            .isEqualTo(curso.slug());

        assertThat(
            cursoService.obtener(curso.id()).titulo()
        ).isEqualTo("Curso Actualizado");

        assertThat(cursoService.listarTodos())
            .extracting(CursoResponse::id)
            .contains(curso.id());
    }


    // PRUEBA 2: ACTUALIZAR PRECIO

    @Test
    void debeActualizarPrecioDeBorrador() {

        CursoResponse curso =
            crearCursoPrueba("Curso Prueba Precio");

        CursoResponse actualizado =
            cursoService.actualizarPrecio(
                curso.id(),
                curso.versionId(),
                new PrecioUpdateRequest(
                    new BigDecimal("89.90")
                )
            );

        assertThat(actualizado.precio())
            .isEqualByComparingTo("89.90");

        assertThat(actualizado.moneda())
            .isEqualTo("PEN");
    }


    // PRUEBA 3: PROTEGER VERSION PUBLICADA

    @Test
    void debeRechazarEdicionDeVersionPublicada() {

        CursoResponse curso =
            crearCursoPrueba("Curso Prueba Publicado");

        publicarParaPrueba(curso.versionId());

        CursoUpdateRequest request =
            new CursoUpdateRequest(
                null,
                "Titulo modificado",
                null,
                null,
                null,
                null
            );

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> cursoService.actualizar(
                curso.id(),
                request
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 4: PROTEGER PRECIO PUBLICADO

    @Test
    void debeRechazarCambioDePrecioPublicado() {

        CursoResponse curso =
            crearCursoPrueba("Curso Prueba Precio Publicado");

        publicarParaPrueba(curso.versionId());

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> cursoService.actualizarPrecio(
                curso.id(),
                curso.versionId(),
                new PrecioUpdateRequest(
                    new BigDecimal("99.90")
                )
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 5: CREAR NUEVA VERSION

    @Test
    void debeCrearNuevaVersionYConservarAnterior() {

        CursoResponse primera =
            crearCursoPrueba("Curso Prueba Version");

        publicarParaPrueba(primera.versionId());

        CursoResponse segunda =
            cursoService.crearVersion(primera.id());

        assertThat(segunda.id())
            .isEqualTo(primera.id());

        assertThat(segunda.versionId())
            .isNotEqualTo(primera.versionId());

        assertThat(segunda.numeroVersion())
            .isEqualTo(2);

        assertThat(segunda.estado())
            .isEqualTo(EstadoVersion.BORRADOR);

        assertThat(segunda.precio())
            .isEqualByComparingTo(primera.precio());


        // MODIFICAR NUEVA VERSION

        cursoService.actualizar(
            primera.id(),
            new CursoUpdateRequest(
                null,
                "Curso Version Dos",
                null,
                null,
                null,
                null
            )
        );

        cursoService.actualizarPrecio(
            primera.id(),
            segunda.versionId(),
            new PrecioUpdateRequest(
                new BigDecimal("79.90")
            )
        );


        // VERIFICAR HISTORIAL

        List<CursoResponse> versiones =
            cursoService.listarVersiones(primera.id());

        assertThat(versiones).hasSize(2);

        CursoResponse versionDos = versiones.get(0);
        CursoResponse versionUno = versiones.get(1);

        assertThat(versionDos.numeroVersion())
            .isEqualTo(2);

        assertThat(versionDos.titulo())
            .isEqualTo("Curso Version Dos");

        assertThat(versionDos.precio())
            .isEqualByComparingTo("79.90");

        assertThat(versionUno.estado())
            .isEqualTo(EstadoVersion.PUBLICADA);

        assertThat(versionUno.titulo())
            .isEqualTo(primera.titulo());

        assertThat(versionUno.precio())
            .isEqualByComparingTo("49.90");

        assertThat(cursoService.listarTodos())
            .filteredOn(c -> c.id().equals(primera.id()))
            .hasSize(1);
    }


    // PRUEBA 6: IMPEDIR DOS BORRADORES

    @Test
    void debeRechazarNuevaVersionSiExisteBorrador() {

        CursoResponse curso =
            crearCursoPrueba("Curso Prueba Doble Borrador");

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> cursoService.crearVersion(curso.id())
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }


    // PRUEBA 7: IMPEDIR MODIFICAR VERSION DE OTRO CURSO

    @Test
    void debeRechazarVersionDeOtroCurso() {

        CursoResponse cursoUno =
            crearCursoPrueba("Curso Prueba Ajeno Uno");

        CursoResponse cursoDos =
            crearCursoPrueba("Curso Prueba Ajeno Dos");

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> cursoService.actualizarPrecio(
                cursoUno.id(),
                cursoDos.versionId(),
                new PrecioUpdateRequest(
                    new BigDecimal("59.90")
                )
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.NOT_FOUND);
    }


    // PRUEBA 8: RECHAZAR PRECIO INVALIDO

    @Test
    void debeRechazarPrecioNegativo() {

        CursoResponse curso =
            crearCursoPrueba("Curso Prueba Precio Invalido");

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> cursoService.actualizarPrecio(
                curso.id(),
                curso.versionId(),
                new PrecioUpdateRequest(
                    new BigDecimal("-10.00")
                )
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }


    // METODOS AUXILIARES

    private CursoResponse crearCursoPrueba(
            String titulo) {

        Integer categoriaId = categoriaService.crear(
            new CategoriaCreateRequest(
                "Categoria " + titulo,
                "Categoria para pruebas"
            )
        ).id();

        return cursoService.crear(
            new CursoCreateRequest(
                categoriaId,
                titulo,
                "Descripcion del curso",
                NivelCurso.BASICO,
                null,
                new BigDecimal("49.90"),
                List.of()
            )
        );
    }


    private void publicarParaPrueba(
            Integer versionId) {

        CursoVersion version =
            cursoVersionRepository.findById(versionId)
                .orElseThrow();

        version.setEstado(EstadoVersion.PUBLICADA);
        version.setPublicadoEn(Instant.now());

        cursoVersionRepository.saveAndFlush(version);
    }
}
