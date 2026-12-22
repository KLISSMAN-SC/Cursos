package com.aulabreve.catalogo.controller;

import com.aulabreve.catalogo.dto.etiqueta.EtiquetaResponse;
import com.aulabreve.catalogo.service.EtiquetaService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tags")
@RequiredArgsConstructor
public class EtiquetaController {

    private final EtiquetaService etiquetaService;

    @GetMapping
    public List<EtiquetaResponse> listar() {

        return etiquetaService.listar();
    }

    @GetMapping("/{id}")
    public EtiquetaResponse obtener(
            @PathVariable Integer id) {

        return etiquetaService.obtener(id);
    }
}
