package com.aulabreve.catalogo.controller;

import com.aulabreve.catalogo.dto.curso.CursoCreateRequest;
import com.aulabreve.catalogo.dto.curso.CursoUpdateRequest;
import com.aulabreve.catalogo.dto.curso.PrecioUpdateRequest;
import com.aulabreve.catalogo.dto.curso.CursoResponse;

import com.aulabreve.catalogo.service.CursoService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/courses")
@RequiredArgsConstructor
public class AdminCursoController {

    private final CursoService cursoService;


    // CREAR CURSO

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CursoResponse crear(
            @Valid @RequestBody CursoCreateRequest request) {

        return cursoService.crear(request);
    }


    // LISTAR CURSOS

    @GetMapping
    public List<CursoResponse> listar() {

        return cursoService.listarTodos();
    }


    // CONSULTAR CURSO

    @GetMapping("/{id}")
    public CursoResponse obtener(
            @PathVariable Integer id) {

        return cursoService.obtener(id);
    }


    // ACTUALIZAR CURSO

    @PatchMapping("/{id}")
    public CursoResponse actualizar(
            @PathVariable Integer id,
            @Valid @RequestBody CursoUpdateRequest request) {

        return cursoService.actualizar(id, request);
    }


    // LISTAR VERSIONES

    @GetMapping("/{id}/versions")
    public List<CursoResponse> listarVersiones(
            @PathVariable Integer id) {

        return cursoService.listarVersiones(id);
    }


    // CREAR NUEVA VERSION

    @PostMapping("/{id}/versions")
    @ResponseStatus(HttpStatus.CREATED)
    public CursoResponse crearVersion(
            @PathVariable Integer id) {

        return cursoService.crearVersion(id);
    }


    // ACTUALIZAR PRECIO

    @PatchMapping("/{id}/versions/{versionId}/price")
    public CursoResponse actualizarPrecio(
            @PathVariable Integer id,
            @PathVariable Integer versionId,
            @Valid @RequestBody PrecioUpdateRequest request) {

        return cursoService.actualizarPrecio(
            id,
            versionId,
            request
        );
    }
}
