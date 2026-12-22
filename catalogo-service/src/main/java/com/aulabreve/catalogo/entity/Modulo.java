package com.aulabreve.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
    name = "modulos",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_modulo_orden",
            columnNames = {"curso_version_id", "orden"}
        )
    }
)
public class Modulo extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "curso_version_id", nullable = false)
    private CursoVersion cursoVersion;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Column(nullable = false)
    private Integer orden;
}
