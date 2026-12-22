package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.etiqueta.EtiquetaCreateRequest;
import com.aulabreve.catalogo.dto.etiqueta.EtiquetaUpdateRequest;
import com.aulabreve.catalogo.dto.etiqueta.EtiquetaResponse;

import com.aulabreve.catalogo.entity.Etiqueta;
import com.aulabreve.catalogo.repository.EtiquetaRepository;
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
public class EtiquetaService {

    private final EtiquetaRepository etiquetaRepository;

    // LISTAR ETIQUETAS

    public List<EtiquetaResponse> listar() {

        return etiquetaRepository
            .findAllByOrderByNombreAsc()
            .stream()
            .map(this::convertir)
            .toList();
    }

    // OBTENER ETIQUETA

    public EtiquetaResponse obtener(Integer id) {

        return convertir(buscarPorId(id));
    }

    // CREAR ETIQUETA

    @Transactional
    public EtiquetaResponse crear(
            EtiquetaCreateRequest request) {

        String nombre = normalizarNombre(request.nombre());
        String slug = generarSlug(nombre);

        if (etiquetaRepository.existsByNombreIgnoreCase(nombre)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe una etiqueta con ese nombre"
            );
        }

        if (etiquetaRepository.existsBySlug(slug)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe una etiqueta con ese slug"
            );
        }

        Etiqueta etiqueta = new Etiqueta();

        etiqueta.setNombre(nombre);
        etiqueta.setSlug(slug);

        return convertir(guardar(etiqueta));
    }

    // ACTUALIZAR ETIQUETA

    @Transactional
    public EtiquetaResponse actualizar(
            Integer id,
            EtiquetaUpdateRequest request) {

        Etiqueta etiqueta = buscarPorId(id);

        String nuevoNombre = normalizarNombre(request.nombre());
        String nuevoSlug = generarSlug(nuevoNombre);

        if (!etiqueta.getNombre().equalsIgnoreCase(nuevoNombre)
            && etiquetaRepository.existsByNombreIgnoreCase(nuevoNombre)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe una etiqueta con ese nombre"
            );
        }

        if (!etiqueta.getSlug().equals(nuevoSlug)
            && etiquetaRepository.existsBySlug(nuevoSlug)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe una etiqueta con ese slug"
            );
        }

        etiqueta.setNombre(nuevoNombre);
        etiqueta.setSlug(nuevoSlug);

        return convertir(guardar(etiqueta));
    }

    // METODOS PRIVADOS

    private Etiqueta buscarPorId(Integer id) {

        return etiquetaRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Etiqueta no encontrada"
            ));
    }

    private String normalizarNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El nombre es obligatorio"
            );
        }

        String normalizado = nombre.strip();

        if (normalizado.length() > 50) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El nombre no puede superar 50 caracteres"
            );
        }

        return normalizado;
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

    private Etiqueta guardar(Etiqueta etiqueta) {

        try {

            return etiquetaRepository.saveAndFlush(etiqueta);

        } catch (DataIntegrityViolationException ex) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Conflicto al guardar la etiqueta",
                ex
            );
        }
    }

    private EtiquetaResponse convertir(Etiqueta etiqueta) {

        return new EtiquetaResponse(
            etiqueta.getId(),
            etiqueta.getNombre(),
            etiqueta.getSlug()
        );
    }
}
