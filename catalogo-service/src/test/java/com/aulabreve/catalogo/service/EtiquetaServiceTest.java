package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.etiqueta.EtiquetaCreateRequest;
import com.aulabreve.catalogo.dto.etiqueta.EtiquetaUpdateRequest;
import com.aulabreve.catalogo.dto.etiqueta.EtiquetaResponse;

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
class EtiquetaServiceTest {

    @Autowired
    private EtiquetaService etiquetaService;

    @Test
    void debeCrearYActualizarEtiqueta() {

        EtiquetaResponse creada =
            etiquetaService.crear(
                new EtiquetaCreateRequest(
                    "Spring Boot Prueba"
                )
            );

        assertThat(creada.id()).isNotNull();

        assertThat(creada.slug())
            .isEqualTo("spring-boot-prueba");

        EtiquetaResponse consultada =
            etiquetaService.obtener(creada.id());

        assertThat(consultada.nombre())
            .isEqualTo("Spring Boot Prueba");

        EtiquetaResponse actualizada =
            etiquetaService.actualizar(
                creada.id(),
                new EtiquetaUpdateRequest(
                    "Java Backend Prueba"
                )
            );

        assertThat(actualizada.nombre())
            .isEqualTo("Java Backend Prueba");

        assertThat(actualizada.slug())
            .isEqualTo("java-backend-prueba");

        assertThat(etiquetaService.listar())
            .extracting(EtiquetaResponse::id)
            .contains(creada.id());
    }

    @Test
    void debeRechazarEtiquetaDuplicada() {

        etiquetaService.crear(
            new EtiquetaCreateRequest(
                "Java Prueba Duplicada"
            )
        );

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> etiquetaService.crear(
                new EtiquetaCreateRequest(
                    "JAVA PRUEBA DUPLICADA"
                )
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void debeRechazarSlugDuplicado() {

        etiquetaService.crear(
            new EtiquetaCreateRequest(
                "Programación Prueba"
            )
        );

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> etiquetaService.crear(
                new EtiquetaCreateRequest(
                    "Programacion Prueba"
                )
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void debeRechazarNombreVacio() {

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> etiquetaService.crear(
                new EtiquetaCreateRequest("   ")
            )
        );

        assertThat(error.getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
