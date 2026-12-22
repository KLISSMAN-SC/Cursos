package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.categoria.CategoriaCreateRequest;
import com.aulabreve.catalogo.dto.categoria.CategoriaUpdateRequest;
import com.aulabreve.catalogo.dto.categoria.CategoriaResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class CategoriaServiceTest {

    @Autowired
    private CategoriaService categoriaService;

    @Test
    void debeCrearActualizarYDesactivarCategoria() {

        CategoriaCreateRequest request =
            new CategoriaCreateRequest(
                "Programacion Prueba Service",
                "Cursos de programacion"
            );

        CategoriaResponse creada =
            categoriaService.crear(request);

        assertThat(creada.id()).isNotNull();

        assertThat(creada.slug())
            .isEqualTo("programacion-prueba-service");

        assertThat(creada.activo()).isTrue();

        CategoriaUpdateRequest actualizacion =
            new CategoriaUpdateRequest(
                "Desarrollo Web Prueba Service",
                "Cursos de desarrollo web",
                true
            );

        CategoriaResponse actualizada =
            categoriaService.actualizar(
                creada.id(),
                actualizacion
            );

        assertThat(actualizada.nombre())
            .isEqualTo("Desarrollo Web Prueba Service");

        assertThat(actualizada.slug())
            .isEqualTo("desarrollo-web-prueba-service");

        CategoriaUpdateRequest desactivacion =
            new CategoriaUpdateRequest(
                null,
                null,
                false
            );

        CategoriaResponse desactivada =
            categoriaService.actualizar(
                creada.id(),
                desactivacion
            );

        assertThat(desactivada.activo()).isFalse();

        assertThat(categoriaService.listarActivas())
            .extracting(CategoriaResponse::id)
            .doesNotContain(creada.id());

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> categoriaService.obtenerActiva(creada.id())
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void debeRechazarCategoriaDuplicada() {

        categoriaService.crear(
            new CategoriaCreateRequest(
                "Diseno Grafico Prueba Service",
                "Cursos de diseno"
            )
        );

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> categoriaService.crear(
                new CategoriaCreateRequest(
                    "DISENO GRAFICO PRUEBA SERVICE",
                    "Categoria duplicada"
                )
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }
}
