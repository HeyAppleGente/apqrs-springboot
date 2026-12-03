package com.apqrs.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Historial (línea de tiempo) de una cita o PQRS. */
@Entity
@Table(name = "Seguimiento")
@Getter @Setter
public class Seguimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_seguimiento")
    private Integer idSeguimiento;

    @Column(nullable = false, length = 200)
    private String comentario;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    @ManyToOne(optional = false)
    @JoinColumn(name = "Citas_id_citas")
    private Cita cita;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Usuario_idUsuario")
    private Usuario usuario;

    @ManyToOne
    @JoinColumn(name = "PQRS_id_pqrs")
    private Pqrs pqrs;
}
