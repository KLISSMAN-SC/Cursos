package com.aulabreve.catalogo.controller;

import com.aulabreve.catalogo.dto.categoria.CategoriaCreateRequest;
import com.aulabreve.catalogo.dto.categoria.CategoriaUpdateRequest;
import com.aulabreve.catalogo.dto.categoria.CategoriaResponse;
import com.aulabreve.catalogo.service.CategoriaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/categories")
@RequiredArgsConstructor
public class AdminCategoriaController {

    private final CategoriaService categoriaService;

    @GetMapping
    public List<CategoriaResponse> listarTodas() {

        return categoriaService.listarTodas();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaResponse crear(
            @Valid @RequestBody CategoriaCreateRequest request) {

        return categoriaService.crear(request);
    }

    @PatchMapping("/{id}")
    public CategoriaResponse actualizar(
            @PathVariable Integer id,
            @Valid @RequestBody CategoriaUpdateRequest request) {

        return categoriaService.actualizar(id, request);
    }
}
