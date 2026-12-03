package com.apqrs.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "PQRS")
@Getter @Setter
public class Pqrs {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pqrs")
    private Integer idPqrs;

    @Column(nullable = false, length = 90)
    private String asunto;

    @Column(nullable = false, length = 500)
    private String descripcion;

    /** Vacía mientras la PQRS está pendiente. */
    @Column(nullable = false, length = 500)
    private String respuesta = "";

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;

    @Column(name = "fecha_respuesta", nullable = false)
    private LocalDateTime fechaRespuesta;

    @ManyToOne(optional = false)
    @JoinColumn(name = "TipoPqrs_id_tipo_pqrs")
    private TipoPqrs tipo;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Usuario_idUsuario")
    private Usuario usuario;

    public boolean isResuelta() {
        return respuesta != null && !respuesta.isBlank();
    }

    /** Código visible: PQRS-007. */
    public String getCodigo() {
        return String.format("PQRS-%03d", idPqrs);
    }
}
