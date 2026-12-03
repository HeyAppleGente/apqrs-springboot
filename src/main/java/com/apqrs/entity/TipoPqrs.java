package com.apqrs.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Petición, Queja, Reclamo o Sugerencia, con su plazo de atención en días hábiles. */
@Entity
@Table(name = "TipoPqrs")
@Getter @Setter
public class TipoPqrs {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tipo_pqrs")
    private Integer idTipoPqrs;

    // OJO: en tu BD la columna se llama " nombre_tipo_pqrs" (con un espacio al inicio).
    // Las comillas invertidas le dicen a Hibernate que respete ese nombre tal cual.
    @Column(name = "` nombre_tipo_pqrs`", nullable = false, length = 45)
    private String nombre;

    @Column(name = "dias_plazo", nullable = false)
    private Integer diasPlazo = 15;
}
