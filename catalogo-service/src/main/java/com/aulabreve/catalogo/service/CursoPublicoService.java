package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.curso.CursoPaginaResponse;
import com.aulabreve.catalogo.dto.curso.CursoResponse;

import com.aulabreve.catalogo.entity.Curso;
import com.aulabreve.catalogo.entity.CursoVersion;
import com.aulabreve.catalogo.entity.Etiqueta;
import com.aulabreve.catalogo.entity.PrecioCurso;

import com.aulabreve.catalogo.enums.EstadoVersion;
import com.aulabreve.catalogo.enums.NivelCurso;

import com.aulabreve.catalogo.repository.CursoPublicoFila;
import com.aulabreve.catalogo.repository.CursoVersionRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CursoPublicoService {

    private final CursoVersionRepository cursoVersionRepository;

    private static final Set<String> ORDENES_PERMITIDOS = Set.of(
        "title,asc",
        "title,desc",
        "price,asc",
        "price,desc",
        "publishedAt,asc",
        "publishedAt,desc"
    );


    // LISTAR CURSOS PUBLICADOS

    public CursoPaginaResponse listar(

            String search,
            Integer categoryId,
            NivelCurso level,
            Integer tagId,
            int page,
            int size,
            String sort) {

        validarPaginacion(page, size);

        validarFiltros(categoryId, tagId);

        String orden = validarOrden(sort);

        String patron = generarPatronBusqueda(search);

        List<NivelCurso> niveles = level == null

            ? List.of(NivelCurso.values())

            : List.of(level);


        // BUSCAR CURSOS PUBLICADOS

        Page<CursoPublicoFila> resultado =
            cursoVersionRepository.buscarPublicados(

                EstadoVersion.PUBLICADA,

                patron,

                categoryId == null ? 0 : categoryId,

                niveles,

                tagId == null ? 0 : tagId,

                orden,

                PageRequest.of(page, size)
            );


        // CONVERTIR RESULTADOS

        List<CursoResponse> cursos = resultado
            .getContent()
            .stream()
            .map(this::convertir)
            .toList();


        // DEVOLVER RESPUESTA PAGINADA

        return new CursoPaginaResponse(

            cursos,
            resultado.getNumber(),
            resultado.getSize(),
            resultado.getTotalElements(),
            resultado.getTotalPages(),
            resultado.isFirst(),
            resultado.isLast()
        );
    }


    // OBTENER DETALLE PUBLICO

    public CursoResponse obtener(Integer cursoId) {

        CursoPublicoFila fila = cursoVersionRepository
            .buscarDetallePublicado(
                cursoId,
                EstadoVersion.PUBLICADA
            )
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Curso publicado no encontrado"
            ));

        return convertir(fila);
    }


    // VALIDAR PAGINACION

    private void validarPaginacion(int page, int size) {

        if (page < 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La pagina no puede ser negativa"
            );
        }

        if (size < 1 || size > 50) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El tamano de pagina debe estar entre 1 y 50"
            );
        }

        if ((long) page * size > Integer.MAX_VALUE) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La pagina solicitada es demasiado grande"
            );
        }
    }


    // VALIDAR FILTROS

    private void validarFiltros(
            Integer categoryId,
            Integer tagId) {

        if (categoryId != null && categoryId <= 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Identificador de categoria invalido"
            );
        }

        if (tagId != null && tagId <= 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Identificador de etiqueta invalido"
            );
        }
    }


    // VALIDAR ORDENAMIENTO

    private String validarOrden(String sort) {

        if (sort == null || sort.isBlank()) {

            return "publishedAt,desc";
        }

        if (!ORDENES_PERMITIDOS.contains(sort)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Ordenamiento no permitido"
            );
        }

        return sort;
    }


    // GENERAR PATRON DE BUSQUEDA

    private String generarPatronBusqueda(String search) {

        if (search == null || search.isBlank()) {
            return "%";
        }

        String texto = search.strip()
            .toLowerCase(Locale.ROOT);

        if (texto.length() > 150) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La busqueda no puede superar 150 caracteres"
            );
        }

        texto = texto
            .replace("!", "!!")
            .replace("%", "!%")
            .replace("_", "!_");

        return "%" + texto + "%";
    }


    // CONVERTIR A DTO

    private CursoResponse convertir(CursoPublicoFila fila) {

        CursoVersion version = fila.version();

        Curso curso = version.getCurso();

        PrecioCurso precio = fila.precio();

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
