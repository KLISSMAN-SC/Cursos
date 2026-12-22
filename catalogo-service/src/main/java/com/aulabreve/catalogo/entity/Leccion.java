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
    name = "lecciones",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_leccion_orden",
            columnNames = {"modulo_id", "orden"}
        )
    }
)
public class Leccion extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "modulo_id", nullable = false)
    private Modulo modulo;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Column(nullable = false)
    private Integer orden;

    @Column(name = "duracion_segundos", nullable = false)
    private Integer duracionSegundos = 0;
}
