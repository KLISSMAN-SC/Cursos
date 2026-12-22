package com.aulabreve.catalogo.service;

import com.aulabreve.catalogo.dto.curso.CursoResponse;

import com.aulabreve.catalogo.entity.Curso;
import com.aulabreve.catalogo.entity.CursoVersion;
import com.aulabreve.catalogo.entity.Modulo;
import com.aulabreve.catalogo.entity.PrecioCurso;

import com.aulabreve.catalogo.enums.EstadoVersion;

import com.aulabreve.catalogo.repository.CursoRepository;
import com.aulabreve.catalogo.repository.CursoVersionRepository;
import com.aulabreve.catalogo.repository.PrecioCursoRepository;
import com.aulabreve.catalogo.repository.ModuloRepository;
import com.aulabreve.catalogo.repository.LeccionRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PublicacionService {

    private final CursoRepository cursoRepository;

    private final CursoVersionRepository cursoVersionRepository;

    private final PrecioCursoRepository precioCursoRepository;

    private final ModuloRepository moduloRepository;

    private final LeccionRepository leccionRepository;

    private final CursoService cursoService;


    // PUBLICAR CURSO

    @Transactional
    public CursoResponse publicar(Integer cursoId) {

        // 1. BLOQUEAR CURSO

        Curso curso = bloquearCurso(cursoId);


        // 2. RECUPERAR ULTIMA VERSION

        CursoVersion version = cursoVersionRepository
            .findFirstByCurso_IdOrderByNumeroVersionDesc(
                cursoId
            )
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "El curso no tiene versiones"
            ));


        // 3. COMPROBAR ESTADO

        if (version.getEstado() != EstadoVersion.BORRADOR) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Solo se puede publicar una version en borrador"
            );
        }


        // 4. VALIDAR REQUISITOS

        validarRequisitos(curso, version);


        // 5. RETIRAR VERSION PUBLICADA ANTERIOR

        List<CursoVersion> anteriores =
            cursoVersionRepository.findByCurso_IdAndEstado(

                cursoId,
                EstadoVersion.PUBLICADA
            );

        for (CursoVersion anterior : anteriores) {

            anterior.setEstado(EstadoVersion.RETIRADA);

            cursoVersionRepository.save(anterior);
        }

        // SINCRONIZAR ANTES DE PUBLICAR LA NUEVA VERSION

        cursoVersionRepository.flush();


        // 6. PUBLICAR NUEVA VERSION

        version.setEstado(EstadoVersion.PUBLICADA);

        version.setPublicadoEn(Instant.now());

        cursoVersionRepository.saveAndFlush(version);


        // 7. DEVOLVER CURSO PUBLICADO

        return cursoService.obtener(cursoId);
    }


    // DESPUBLICAR CURSO

    @Transactional
    public void despublicar(Integer cursoId) {

        bloquearCurso(cursoId);

        CursoVersion publicada =
            cursoVersionRepository
                .findByCurso_IdAndEstado(
                    cursoId,
                    EstadoVersion.PUBLICADA
                )
                .stream()
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El curso no tiene una version publicada"
                ));

        publicada.setEstado(EstadoVersion.RETIRADA);

        cursoVersionRepository.saveAndFlush(publicada);
    }


    // VALIDAR REQUISITOS DE PUBLICACION

    private void validarRequisitos(
            Curso curso,
            CursoVersion version) {


        // VALIDAR CATEGORIA

        if (!curso.getCategoria().isActivo()) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "No se puede publicar un curso con categoria inactiva"
            );
        }


        // VALIDAR TITULO

        if (version.getTitulo() == null
                || version.getTitulo().isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El curso debe tener un titulo"
            );
        }


        // VALIDAR DESCRIPCION

        if (version.getDescripcion() == null
                || version.getDescripcion().isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El curso debe tener una descripcion"
            );
        }


        // VALIDAR NIVEL

        if (version.getNivel() == null) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El curso debe tener un nivel academico"
            );
        }


        // VALIDAR PRECIO

        PrecioCurso precio =
            precioCursoRepository
                .findByCursoVersion_Id(version.getId())
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El curso debe tener un precio registrado"
                ));

        if (precio.getMonto() == null
                || precio.getMonto().signum() <= 0) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El precio debe ser mayor a cero"
            );
        }

        if (!"PEN".equals(precio.getMoneda())) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "La moneda del curso debe ser PEN"
            );
        }


        // VALIDAR MODULOS

        List<Modulo> modulos = moduloRepository
            .findByCursoVersion_IdOrderByOrdenAsc(
                version.getId()
            );

        if (modulos.isEmpty()) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El curso debe tener al menos un modulo"
            );
        }


        // VALIDAR LECCIONES DE CADA MODULO

        for (Modulo modulo : modulos) {

            long cantidadLecciones =
                leccionRepository.countByModulo_Id(
                    modulo.getId()
                );

            if (cantidadLecciones == 0) {

                throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "El modulo " + modulo.getTitulo()
                        + " debe tener al menos una leccion"
                );
            }
        }


        // PENDIENTE FASE 10:
        // VALIDAR VIDEOS Y RECURSOS EDUCATIVOS
    }


    // BLOQUEAR CURSO DURANTE LA OPERACION

    private Curso bloquearCurso(Integer cursoId) {

        return cursoRepository
            .findByIdParaActualizar(cursoId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Curso no encontrado"
            ));
    }
}
