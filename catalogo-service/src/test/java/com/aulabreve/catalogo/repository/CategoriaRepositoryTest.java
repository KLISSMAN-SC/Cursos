package com.aulabreve.catalogo.repository;

import com.aulabreve.catalogo.entity.Categoria;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class CategoriaRepositoryTest {

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    void debeGuardarYConsultarCategoria() {

        Categoria categoria = new Categoria();
        categoria.setNombre("Categoria prueba JPA");
        categoria.setSlug("categoria-prueba-jpa");
        categoria.setDescripcion("Prueba de integracion");
        categoria.setActivo(true);

        Categoria guardada =
                categoriaRepository.saveAndFlush(categoria);

        assertThat(guardada.getId()).isNotNull();

        assertThat(
            categoriaRepository.findBySlug("categoria-prueba-jpa")
        ).isPresent();

        assertThat(
            categoriaRepository.existsByNombreIgnoreCase(
                "CATEGORIA PRUEBA JPA")
        ).isTrue();

        assertThat(
            categoriaRepository.findByActivoTrueOrderByNombreAsc()
        ).extracting(Categoria::getId)
         .contains(guardada.getId());
    }
}
