package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.categoria.CategoriaCreateRequest;
import com.aulabreve.catalogo.dto.categoria.CategoriaUpdateRequest;
import com.aulabreve.catalogo.dto.categoria.CategoriaResponse;
import com.aulabreve.catalogo.entity.Categoria;
import com.aulabreve.catalogo.repository.CategoriaRepository;
import com.aulabreve.catalogo.util.SlugUtils;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;

    // LISTAR CATEGORIAS PUBLICAS

    public List<CategoriaResponse> listarActivas() {

        return categoriaRepository
            .findByActivoTrueOrderByNombreAsc()
            .stream()
            .map(this::convertir)
            .toList();
    }

    // LISTAR TODAS LAS CATEGORIAS PARA EL ADMINISTRADOR

    public List<CategoriaResponse> listarTodas() {

        return categoriaRepository.findAll(
            org.springframework.data.domain.Sort.by("nombre")
        )
        .stream()
        .map(this::convertir)
        .toList();
    }

    // OBTENER CATEGORIA PUBLICA

    public CategoriaResponse obtenerActiva(Integer id) {

        Categoria categoria = categoriaRepository.findById(id)
            .filter(Categoria::isActivo)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Categoria no encontrada"
            ));

        return convertir(categoria);
    }

    // CREAR CATEGORIA

    @Transactional
    public CategoriaResponse crear(CategoriaCreateRequest request) {

        String nombre = normalizarNombre(request.nombre());
        String slug = generarSlug(nombre);

        if (categoriaRepository.existsByNombreIgnoreCase(nombre)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe una categoria con ese nombre"
            );
        }

        if (categoriaRepository.existsBySlug(slug)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe una categoria con ese slug"
            );
        }

        Categoria categoria = new Categoria();

        categoria.setNombre(nombre);
        categoria.setSlug(slug);
        categoria.setDescripcion(request.descripcion());
        categoria.setActivo(true);

        return convertir(guardar(categoria));
    }

    // ACTUALIZAR CATEGORIA

    @Transactional
    public CategoriaResponse actualizar(
            Integer id,
            CategoriaUpdateRequest request) {

        Categoria categoria = buscarPorId(id);

        if (request.nombre() != null) {

            String nuevoNombre = normalizarNombre(request.nombre());
            String nuevoSlug = generarSlug(nuevoNombre);

            if (!categoria.getNombre().equalsIgnoreCase(nuevoNombre)
                && categoriaRepository.existsByNombreIgnoreCase(nuevoNombre)) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una categoria con ese nombre"
                );
            }

            if (!categoria.getSlug().equals(nuevoSlug)
                && categoriaRepository.existsBySlug(nuevoSlug)) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una categoria con ese slug"
                );
            }

            categoria.setNombre(nuevoNombre);
            categoria.setSlug(nuevoSlug);
        }

        if (request.descripcion() != null) {
            categoria.setDescripcion(request.descripcion());
        }

        if (request.activo() != null) {
            categoria.setActivo(request.activo());
        }

        return convertir(guardar(categoria));
    }

    // METODOS PRIVADOS

    private Categoria buscarPorId(Integer id) {

        return categoriaRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Categoria no encontrada"
            ));
    }

    private String normalizarNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El nombre es obligatorio"
            );
        }

        return nombre.strip();
    }

    private String generarSlug(String nombre) {

        String slug = SlugUtils.generar(nombre);

        if (slug.isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No se pudo generar un slug valido"
            );
        }

        return slug;
    }

    private Categoria guardar(Categoria categoria) {

        try {

            return categoriaRepository.saveAndFlush(categoria);

        } catch (DataIntegrityViolationException ex) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Conflicto al guardar la categoria",
                ex
            );
        }
    }

    private CategoriaResponse convertir(Categoria categoria) {

        return new CategoriaResponse(
            categoria.getId(),
            categoria.getNombre(),
            categoria.getSlug(),
            categoria.getDescripcion(),
            categoria.isActivo()
        );
    }
}
