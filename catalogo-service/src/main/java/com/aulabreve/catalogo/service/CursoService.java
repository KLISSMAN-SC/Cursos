package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.curso.CursoCreateRequest;
import com.aulabreve.catalogo.dto.curso.CursoResponse;

import com.aulabreve.catalogo.entity.Categoria;
import com.aulabreve.catalogo.entity.Curso;
import com.aulabreve.catalogo.entity.CursoVersion;
import com.aulabreve.catalogo.entity.Etiqueta;
import com.aulabreve.catalogo.entity.PrecioCurso;

import com.aulabreve.catalogo.enums.EstadoVersion;

import com.aulabreve.catalogo.repository.CategoriaRepository;
import com.aulabreve.catalogo.repository.CursoRepository;
import com.aulabreve.catalogo.repository.CursoVersionRepository;
import com.aulabreve.catalogo.repository.EtiquetaRepository;
import com.aulabreve.catalogo.repository.PrecioCursoRepository;

import com.aulabreve.catalogo.util.SlugUtils;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CursoService {

    private final CursoRepository cursoRepository;

    private final CursoVersionRepository cursoVersionRepository;

    private final PrecioCursoRepository precioCursoRepository;

    private final CategoriaRepository categoriaRepository;

    private final EtiquetaRepository etiquetaRepository;


    // CREAR CURSO

    @Transactional
    public CursoResponse crear(CursoCreateRequest request) {

        // 1. VALIDAR CATEGORIA

        Categoria categoria = categoriaRepository
            .findById(request.categoriaId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Categoria no encontrada"
            ));

        if (!categoria.isActivo()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La categoria seleccionada esta inactiva"
            );
        }


        // 2. VALIDAR TITULO Y SLUG

        if (request.titulo() == null
                || request.titulo().isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El titulo es obligatorio"
            );
        }

        String titulo = request.titulo().strip();

        String slug = SlugUtils.generar(titulo);

        if (slug.isBlank() || slug.length() > 180) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No se pudo generar un slug valido"
            );
        }

        if (cursoRepository.existsBySlug(slug)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe un curso con ese slug"
            );
        }


        // 3. VALIDAR ETIQUETAS

        Set<Etiqueta> etiquetas =
            obtenerEtiquetas(request.etiquetaIds());


        try {

            // 4. CREAR CURSO

            Curso curso = new Curso();

            curso.setCategoria(categoria);
            curso.setSlug(slug);
            curso.setEtiquetas(etiquetas);

            Curso cursoGuardado =
                cursoRepository.saveAndFlush(curso);


            // 5. CREAR PRIMERA VERSION

            CursoVersion version = new CursoVersion();

            version.setCurso(cursoGuardado);
            version.setNumeroVersion(1);
            version.setTitulo(titulo);
            version.setDescripcion(request.descripcion());
            version.setNivel(request.nivel());
            version.setMiniaturaUrl(request.miniaturaUrl());
            version.setEstado(EstadoVersion.BORRADOR);

            CursoVersion versionGuardada =
                cursoVersionRepository.saveAndFlush(version);


            // 6. CREAR PRECIO INICIAL

            PrecioCurso precio = new PrecioCurso();

            precio.setCursoVersion(versionGuardada);
            precio.setMonto(request.precio());
            precio.setMoneda("PEN");

            PrecioCurso precioGuardado =
                precioCursoRepository.saveAndFlush(precio);


            // 7. DEVOLVER RESPUESTA

            return convertir(
                cursoGuardado,
                versionGuardada,
                precioGuardado
            );

        } catch (DataIntegrityViolationException ex) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Conflicto al registrar el curso",
                ex
            );
        }
    }


    // VALIDAR Y RECUPERAR ETIQUETAS

    private Set<Etiqueta> obtenerEtiquetas(
            List<Integer> etiquetaIds) {

        if (etiquetaIds == null || etiquetaIds.isEmpty()) {

            return new HashSet<>();
        }

        Set<Integer> ids = new HashSet<>(etiquetaIds);

        if (ids.contains(null)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Las etiquetas contienen un ID invalido"
            );
        }

        List<Etiqueta> etiquetas =
            etiquetaRepository.findAllById(ids);

        if (etiquetas.size() != ids.size()) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Una o mas etiquetas no existen"
            );
        }

        return new HashSet<>(etiquetas);
    }


    // CONVERTIR ENTIDADES A DTO

    private CursoResponse convertir(
            Curso curso,
            CursoVersion version,
            PrecioCurso precio) {

        List<Integer> etiquetaIds = curso.getEtiquetas()
            .stream()
            .map(Etiqueta::getId)
            .sorted()
            .toList();

        return new CursoResponse(

            curso.getId(),
            version.getId(),
            version.getNumeroVersion(),
            curso.getCategoria().getId(),
            curso.getSlug(),
            version.getTitulo(),
            version.getDescripcion(),
            version.getNivel(),
            version.getMiniaturaUrl(),
            version.getEstado(),
            precio.getMonto(),
            precio.getMoneda(),
            etiquetaIds,
            curso.getCreadoEn()
        );
    }
}
