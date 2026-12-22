package com.aulabreve.catalogo.controller;

import com.aulabreve.catalogo.dto.modulo.ModuloCreateRequest;
import com.aulabreve.catalogo.dto.modulo.ModuloUpdateRequest;
import com.aulabreve.catalogo.dto.modulo.ModuloResponse;

import com.aulabreve.catalogo.service.ModuloService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(
    "/api/v1/admin/courses/{courseId}/versions/{versionId}/modules"
)
@RequiredArgsConstructor
public class AdminModuloController {

    private final ModuloService moduloService;


    // LISTAR MODULOS

    @GetMapping
    public List<ModuloResponse> listar(

            @PathVariable Integer courseId,

            @PathVariable Integer versionId) {

        return moduloService.listar(
            courseId,
            versionId
        );
    }


    // CONSULTAR MODULO

    @GetMapping("/{moduleId}")
    public ModuloResponse obtener(

            @PathVariable Integer courseId,

            @PathVariable Integer versionId,

            @PathVariable Integer moduleId) {

        return moduloService.obtener(
            courseId,
            versionId,
            moduleId
        );
    }


    // CREAR MODULO

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ModuloResponse crear(

            @PathVariable Integer courseId,

            @PathVariable Integer versionId,

            @Valid @RequestBody
            ModuloCreateRequest request) {

        return moduloService.crear(
            courseId,
            versionId,
            request
        );
    }


    // ACTUALIZAR MODULO

    @PatchMapping("/{moduleId}")
    public ModuloResponse actualizar(

            @PathVariable Integer courseId,

            @PathVariable Integer versionId,

            @PathVariable Integer moduleId,

            @Valid @RequestBody
            ModuloUpdateRequest request) {

        return moduloService.actualizar(
            courseId,
            versionId,
            moduleId,
            request
        );
    }
}
