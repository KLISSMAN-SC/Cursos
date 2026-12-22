package com.aulabreve.catalogo.controller;

import com.aulabreve.catalogo.dto.curso.CursoPaginaResponse;
import com.aulabreve.catalogo.dto.curso.CursoResponse;

import com.aulabreve.catalogo.enums.NivelCurso;

import com.aulabreve.catalogo.service.CursoPublicoService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CursoController {

    private final CursoPublicoService cursoPublicoService;


    // LISTAR CURSOS PUBLICADOS

    @GetMapping
    public CursoPaginaResponse listar(

            @RequestParam(required = false)
            String search,

            @RequestParam(required = false)
            Integer categoryId,

            @RequestParam(required = false)
            NivelCurso level,

            @RequestParam(required = false)
            Integer tagId,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "10")
            int size,

            @RequestParam(defaultValue = "publishedAt,desc")
            String sort) {

        return cursoPublicoService.listar(

            search,
            categoryId,
            level,
            tagId,
            page,
            size,
            sort
        );
    }


    // CONSULTAR DETALLE DEL CURSO

    @GetMapping("/{id}")
    public CursoResponse obtener(
            @PathVariable Integer id) {

        return cursoPublicoService.obtener(id);
    }
}
