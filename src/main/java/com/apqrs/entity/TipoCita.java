package com.apqrs.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "TIPOCITA")
@Getter @Setter
public class TipoCita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tipo_cita")
    private Integer idTipoCita;

    @Column(nullable = false, length = 45)
    private String nombre;

    @Column(nullable = false)
    private Integer duracion;
}
