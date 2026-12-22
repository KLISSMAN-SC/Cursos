package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.modulo.ModuloCreateRequest;
import com.aulabreve.catalogo.dto.modulo.ModuloUpdateRequest;
import com.aulabreve.catalogo.dto.modulo.ModuloResponse;

import com.aulabreve.catalogo.entity.CursoVersion;
import com.aulabreve.catalogo.entity.Modulo;

import com.aulabreve.catalogo.enums.EstadoVersion;

import com.aulabreve.catalogo.repository.CursoRepository;
import com.aulabreve.catalogo.repository.CursoVersionRepository;
import com.aulabreve.catalogo.repository.ModuloRepository;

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
public class ModuloService {

    private final ModuloRepository moduloRepository;

    private final CursoVersionRepository cursoVersionRepository;

    private final CursoRepository cursoRepository;


    // LISTAR MODULOS DE UNA VERSION

    public List<ModuloResponse> listar(
            Integer cursoId,
            Integer versionId) {

        buscarVersion(cursoId, versionId);

        return moduloRepository
            .findByCursoVersion_IdOrderByOrdenAsc(versionId)
            .stream()
            .map(this::convertir)
            .toList();
    }


    // CONSULTAR UN MODULO

    public ModuloResponse obtener(
            Integer cursoId,
            Integer versionId,
            Integer moduloId) {

        buscarVersion(cursoId, versionId);

        Modulo modulo =
            buscarModulo(versionId, moduloId);

        return convertir(modulo);
    }


    // CREAR MODULO

    @Transactional
    public ModuloResponse crear(
            Integer cursoId,
            Integer versionId,
            ModuloCreateRequest request) {

        // BLOQUEAR CURSO DURANTE LA OPERACION

        bloquearCurso(cursoId);

        CursoVersion version =
            buscarVersion(cursoId, versionId);

        validarBorrador(version);


        // VALIDAR DATOS

        String titulo =
            normalizarTitulo(request.titulo());

        validarOrden(request.orden());

        validarDescripcion(request.descripcion());


        // COMPROBAR ORDEN DISPONIBLE

        if (moduloRepository.existsByCursoVersion_IdAndOrden(
                versionId,
                request.orden())) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe un modulo con ese orden"
            );
        }


        // CREAR MODULO

        Modulo modulo = new Modulo();

        modulo.setCursoVersion(version);
        modulo.setTitulo(titulo);
        modulo.setDescripcion(request.descripcion());
        modulo.setOrden(request.orden());

        return convertir(guardar(modulo));
    }


    // ACTUALIZAR MODULO

    @Transactional
    public ModuloResponse actualizar(
            Integer cursoId,
            Integer versionId,
            Integer moduloId,
            ModuloUpdateRequest request) {

        bloquearCurso(cursoId);

        CursoVersion version =
            buscarVersion(cursoId, versionId);

        validarBorrador(version);

        Modulo modulo =
            buscarModulo(versionId, moduloId);


        // ACTUALIZAR TITULO

        if (request.titulo() != null) {

            modulo.setTitulo(
                normalizarTitulo(request.titulo())
            );
        }


        // ACTUALIZAR DESCRIPCION

        if (request.descripcion() != null) {

            validarDescripcion(request.descripcion());

            modulo.setDescripcion(
                request.descripcion()
            );
        }


        // ACTUALIZAR ORDEN

        if (request.orden() != null) {

            validarOrden(request.orden());

            if (!modulo.getOrden().equals(request.orden())
                && moduloRepository
                    .existsByCursoVersion_IdAndOrden(
                        versionId,
                        request.orden()
                    )) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un modulo con ese orden"
                );
            }

            modulo.setOrden(request.orden());
        }

        return convertir(guardar(modulo));
    }


    // BUSCAR VERSION DEL CURSO

    private CursoVersion buscarVersion(
            Integer cursoId,
            Integer versionId) {

        return cursoVersionRepository
            .findById(versionId)
            .filter(version ->
                version.getCurso()
                    .getId()
                    .equals(cursoId)
            )
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Version no encontrada para este curso"
            ));
    }


    // BUSCAR MODULO DE LA VERSION

    private Modulo buscarModulo(
            Integer versionId,
            Integer moduloId) {

        return moduloRepository
            .findById(moduloId)
            .filter(modulo ->
                modulo.getCursoVersion()
                    .getId()
                    .equals(versionId)
            )
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Modulo no encontrado para esta version"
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


    // VALIDAR ESTADO

    private void validarBorrador(CursoVersion version) {

        if (version.getEstado() != EstadoVersion.BORRADOR) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Solo se pueden modificar modulos de versiones en borrador"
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
                "El titulo del modulo no es valido"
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


    // GUARDAR MODULO

    private Modulo guardar(Modulo modulo) {

        try {

            return moduloRepository.saveAndFlush(modulo);

        } catch (DataIntegrityViolationException ex) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Conflicto al guardar el modulo",
                ex
            );
        }
    }


    // CONVERTIR A DTO

    private ModuloResponse convertir(Modulo modulo) {

        return new ModuloResponse(

            modulo.getId(),

            modulo.getCursoVersion()
                .getCurso()
                .getId(),

            modulo.getCursoVersion()
                .getId(),

            modulo.getTitulo(),

            modulo.getDescripcion(),

            modulo.getOrden(),

            modulo.getCreadoEn(),

            modulo.getActualizadoEn()
        );
    }
}
