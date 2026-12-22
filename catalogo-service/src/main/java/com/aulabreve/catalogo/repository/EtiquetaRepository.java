package com.aulabreve.catalogo.repository;

import com.aulabreve.catalogo.entity.Etiqueta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EtiquetaRepository 
        extends JpaRepository<Etiqueta, Integer> {

    Optional<Etiqueta> findBySlug(String slug);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsBySlug(String slug);

    List<Etiqueta> findAllByOrderByNombreAsc();
}
