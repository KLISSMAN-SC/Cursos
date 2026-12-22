package com.aulabreve.catalogo.controller;

import com.aulabreve.catalogo.dto.etiqueta.EtiquetaCreateRequest;
import com.aulabreve.catalogo.dto.etiqueta.EtiquetaUpdateRequest;
import com.aulabreve.catalogo.dto.etiqueta.EtiquetaResponse;

import com.aulabreve.catalogo.service.EtiquetaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/tags")
@RequiredArgsConstructor
public class AdminEtiquetaController {

    private final EtiquetaService etiquetaService;

    @GetMapping
    public List<EtiquetaResponse> listar() {

        return etiquetaService.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EtiquetaResponse crear(
            @Valid @RequestBody EtiquetaCreateRequest request) {

        return etiquetaService.crear(request);
    }

    @PatchMapping("/{id}")
    public EtiquetaResponse actualizar(
            @PathVariable Integer id,
            @Valid @RequestBody EtiquetaUpdateRequest request) {

        return etiquetaService.actualizar(id, request);
    }
}
