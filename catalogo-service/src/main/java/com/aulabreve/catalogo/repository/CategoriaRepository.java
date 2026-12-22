package com.aulabreve.catalogo.repository;

import com.aulabreve.catalogo.entity.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoriaRepository 
        extends JpaRepository<Categoria, Integer> {

    Optional<Categoria> findBySlug(String slug);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsBySlug(String slug);

    List<Categoria> findByActivoTrueOrderByNombreAsc();
}
