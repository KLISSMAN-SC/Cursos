package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.leccion.LeccionCreateRequest;
import com.aulabreve.catalogo.dto.leccion.LeccionUpdateRequest;
import com.aulabreve.catalogo.dto.leccion.LeccionResponse;

import com.aulabreve.catalogo.entity.Leccion;
import com.aulabreve.catalogo.entity.Modulo;
import com.aulabreve.catalogo.enums.EstadoVersion;

import com.aulabreve.catalogo.repository.CursoRepository;
import com.aulabreve.catalogo.repository.ModuloRepository;
import com.aulabreve.catalogo.repository.LeccionRepository;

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
public class LeccionService {

    private final LeccionRepository leccionRepository;

    private final ModuloRepository moduloRepository;

    private final CursoRepository cursoRepository;


    // LISTAR LECCIONES DE UN MODULO

    public List<LeccionResponse> listar(
            Integer cursoId,
            Integer versionId,
            Integer moduloId) {

        buscarModulo(
            cursoId,
            versionId,
            moduloId
        );

        return leccionRepository
            .findByModulo_IdOrderByOrdenAsc(moduloId)
            .stream()
            .map(this::convertir)
            .toList();
    }


    // CONSULTAR UNA LECCION

    public LeccionResponse obtener(
            Integer cursoId,
            Integer versionId,
            Integer moduloId,
            Integer leccionId) {

        buscarModulo(
            cursoId,
            versionId,
            moduloId
        );

        Leccion leccion =
            buscarLeccion(moduloId, leccionId);

        return convertir(leccion);
    }


    // CREAR LECCION

    @Transactional
    public LeccionResponse crear(
            Integer cursoId,
            Integer versionId,
            Integer moduloId,
            LeccionCreateRequest request) {

        // BLOQUEAR CURSO

        bloquearCurso(cursoId);


        // VALIDAR MODULO Y VERSION

        Modulo modulo = buscarModulo(
            cursoId,
            versionId,
            moduloId
        );

        validarBorrador(modulo);


        // VALIDAR DATOS

        String titulo =
            normalizarTitulo(request.titulo());

        validarDescripcion(request.descripcion());

        validarOrden(request.orden());

        Integer duracion =
            request.duracionSegundos() == null
                ? 0
                : request.duracionSegundos();

        validarDuracion(duracion);


        // VALIDAR ORDEN DISPONIBLE

        if (leccionRepository.existsByModulo_IdAndOrden(
                moduloId,
                request.orden())) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe una leccion con ese orden"
            );
        }


        // CREAR LECCION

        Leccion leccion = new Leccion();

        leccion.setModulo(modulo);
        leccion.setTitulo(titulo);
        leccion.setDescripcion(request.descripcion());
        leccion.setOrden(request.orden());
        leccion.setDuracionSegundos(duracion);

        return convertir(guardar(leccion));
    }


    // ACTUALIZAR LECCION

    @Transactional
    public LeccionResponse actualizar(
            Integer cursoId,
            Integer versionId,
            Integer moduloId,
            Integer leccionId,
            LeccionUpdateRequest request) {

        bloquearCurso(cursoId);

        Modulo modulo = buscarModulo(
            cursoId,
            versionId,
            moduloId
        );

        validarBorrador(modulo);

        Leccion leccion =
            buscarLeccion(moduloId, leccionId);


        // ACTUALIZAR TITULO

        if (request.titulo() != null) {

            leccion.setTitulo(
                normalizarTitulo(request.titulo())
            );
        }


        // ACTUALIZAR DESCRIPCION

        if (request.descripcion() != null) {

            validarDescripcion(request.descripcion());

            leccion.setDescripcion(
                request.descripcion()
            );
        }


        // ACTUALIZAR ORDEN

        if (request.orden() != null) {

            validarOrden(request.orden());

            if (!leccion.getOrden().equals(request.orden())
                && leccionRepository
                    .existsByModulo_IdAndOrden(
                        moduloId,
                        request.orden()
                    )) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una leccion con ese orden"
                );
            }

            leccion.setOrden(request.orden());
        }


        // ACTUALIZAR DURACION

        if (request.duracionSegundos() != null) {

            validarDuracion(
                request.duracionSegundos()
            );

            leccion.setDuracionSegundos(
                request.duracionSegundos()
            );
        }

        return convertir(guardar(leccion));
    }


    // BUSCAR MODULO DEL CURSO Y VERSION

    private Modulo buscarModulo(
            Integer cursoId,
            Integer versionId,
            Integer moduloId) {

        return moduloRepository.findById(moduloId)

            .filter(modulo ->
                modulo.getCursoVersion()
                    .getId()
                    .equals(versionId)
            )

            .filter(modulo ->
                modulo.getCursoVersion()
                    .getCurso()
                    .getId()
                    .equals(cursoId)
            )

            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Modulo no encontrado para este curso y version"
            ));
    }


    // BUSCAR LECCION DEL MODULO

    private Leccion buscarLeccion(
            Integer moduloId,
            Integer leccionId) {

        return leccionRepository.findById(leccionId)

            .filter(leccion ->
                leccion.getModulo()
                    .getId()
                    .equals(moduloId)
            )

            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Leccion no encontrada para este modulo"
            ));
    }


    // BLOQUEAR CURSO

    private void bloquearCurso(Integer cursoId) {

        cursoRepository.findByIdParaActualizar(cursoId)

            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Curso no encontrado"
            ));
    }


    // VALIDAR ESTADO DE LA VERSION

    private void validarBorrador(Modulo modulo) {

        if (modulo.getCursoVersion().getEstado()
                != EstadoVersion.BORRADOR) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Solo se pueden modificar lecciones de versiones en borrador"
            );
        }
    }


    // VALIDAR TITULO

    private String normalizarTitulo(String titulo) {

        if (titulo == null
                || titulo.isBlank()
                || titulo.strip().length() > 150) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El titulo de la leccion no es valido"
            );
        }

        return titulo.strip();
    }


    // VALIDAR DESCRIPCION

    private void validarDescripcion(String descripcion) {

        if (descripcion != null
                && descripcion.length() > 5000) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La descripcion es demasiado extensa"
            );
        }
    }


    // VALIDAR ORDEN

    private void validarOrden(Integer orden) {

        if (orden == null || orden <= 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El orden debe ser mayor a cero"
            );
        }
    }


    // VALIDAR DURACION

    private void validarDuracion(Integer duracion) {

        if (duracion == null || duracion < 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La duracion no puede ser negativa"
            );
        }
    }


    // GUARDAR LECCION

    private Leccion guardar(Leccion leccion) {

        try {

            return leccionRepository.saveAndFlush(leccion);

        } catch (DataIntegrityViolationException ex) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Conflicto al guardar la leccion",
                ex
            );
        }
    }


    // CONVERTIR A DTO

    private LeccionResponse convertir(Leccion leccion) {

        Modulo modulo = leccion.getModulo();

        return new LeccionResponse(

            leccion.getId(),

            modulo.getCursoVersion()
                .getCurso()
                .getId(),

            modulo.getCursoVersion()
                .getId(),

            modulo.getId(),

            leccion.getTitulo(),

            leccion.getDescripcion(),

            leccion.getOrden(),

            leccion.getDuracionSegundos(),

            leccion.getCreadoEn(),

            leccion.getActualizadoEn()
        );
    }
}
