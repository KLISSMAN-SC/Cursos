package com.aulabreve.catalogo.controller;

import com.aulabreve.catalogo.dto.categoria.CategoriaResponse;
import com.aulabreve.catalogo.service.CategoriaService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoriaController {

    private final CategoriaService categoriaService;

    @GetMapping
    public List<CategoriaResponse> listar() {

        return categoriaService.listarActivas();
    }

    @GetMapping("/{id}")
    public CategoriaResponse obtener(
            @PathVariable Integer id) {

        return categoriaService.obtenerActiva(id);
    }
}
