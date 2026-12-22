package com.aulabreve.catalogo.security;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.derechos.token=solo-pruebas-internas")
@AutoConfigureMockMvc
@Transactional
class DerechosTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    static final String URL = "/api/v1/derechos?estudiante_id=7&curso_id={curso}";
    static final String AUTH = "Bearer solo-pruebas-internas";

    @Test
    void requiereCredencialDeServicio() throws Exception {
        mvc.perform(get(URL, 1)).andExpect(status().isUnauthorized());
        mvc.perform(get(URL, 1).header("Authorization", "Bearer otro"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(URL, 0).header("Authorization", AUTH)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/derechos").header("Authorization", AUTH))
                .andExpect(status().isBadRequest());
    }

    private void verificar(int curso, String estado) throws Exception {
        mvc.perform(get(URL, curso).header("Authorization", AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estudiante_id").value(7))
                .andExpect(jsonPath("$.curso_id").value(curso))
                .andExpect(jsonPath("$.estado").value(estado));
    }

    @Test
    void consultaPorParYVigencia() throws Exception {
        String slug = UUID.randomUUID().toString();
        Integer categoria = jdbc.queryForObject(
                "INSERT INTO categorias(nombre, slug) VALUES (?, ?) RETURNING id",
                Integer.class, slug, slug);
        Integer curso = jdbc.queryForObject(
                "INSERT INTO cursos(categoria_id, slug) VALUES (?, ?) RETURNING id",
                Integer.class, categoria, slug);
        verificar(curso, "INEXISTENTE");
        jdbc.update("INSERT INTO derechos_curso VALUES (8, ?, 'ACTIVO', NULL)", curso);
        verificar(curso, "INEXISTENTE");
        jdbc.update("INSERT INTO derechos_curso VALUES (7, ?, 'PENDIENTE', NULL)", curso);
        verificar(curso, "PENDIENTE");
        jdbc.update("UPDATE derechos_curso SET estado='ACTIVO' WHERE curso_id=?", curso);
        verificar(curso, "ACTIVO");
        jdbc.update("UPDATE derechos_curso SET vence_en=now()-interval '1 day' WHERE curso_id=?", curso);
        verificar(curso, "REVOCADO");
        jdbc.update("UPDATE derechos_curso SET estado='REVOCADO', vence_en=NULL WHERE curso_id=?", curso);
        verificar(curso, "REVOCADO");
    }
}
