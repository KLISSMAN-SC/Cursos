package com.aulabreve.catalogo.controller;

import com.aulabreve.catalogo.dto.leccion.LeccionCreateRequest;
import com.aulabreve.catalogo.dto.leccion.LeccionUpdateRequest;
import com.aulabreve.catalogo.dto.leccion.LeccionResponse;

import com.aulabreve.catalogo.service.LeccionService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(
    "/api/v1/admin/courses/{courseId}/versions/{versionId}/modules/{moduleId}/lessons"
)
@RequiredArgsConstructor
public class AdminLeccionController {

    private final LeccionService leccionService;


    // LISTAR LECCIONES

    @GetMapping
    public List<LeccionResponse> listar(

            @PathVariable Integer courseId,

            @PathVariable Integer versionId,

            @PathVariable Integer moduleId) {

        return leccionService.listar(
            courseId,
            versionId,
            moduleId
        );
    }


    // CONSULTAR LECCION

    @GetMapping("/{lessonId}")
    public LeccionResponse obtener(

            @PathVariable Integer courseId,

            @PathVariable Integer versionId,

            @PathVariable Integer moduleId,

            @PathVariable Integer lessonId) {

        return leccionService.obtener(
            courseId,
            versionId,
            moduleId,
            lessonId
        );
    }


    // CREAR LECCION

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LeccionResponse crear(

            @PathVariable Integer courseId,

            @PathVariable Integer versionId,

            @PathVariable Integer moduleId,

            @Valid @RequestBody
            LeccionCreateRequest request) {

        return leccionService.crear(
            courseId,
            versionId,
            moduleId,
            request
        );
    }


    // ACTUALIZAR LECCION

    @PatchMapping("/{lessonId}")
    public LeccionResponse actualizar(

            @PathVariable Integer courseId,

            @PathVariable Integer versionId,

            @PathVariable Integer moduleId,

            @PathVariable Integer lessonId,

            @Valid @RequestBody
            LeccionUpdateRequest request) {

        return leccionService.actualizar(
            courseId,
            versionId,
            moduleId,
            lessonId,
            request
        );
    }
}
