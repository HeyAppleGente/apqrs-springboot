package com.apqrs.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Notificación para administración (usuario = null significa "para todos los administradores"). */
@Entity
@Table(name = "NOTIFICACIONES")
@Getter @Setter
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_notificaciones")
    private Integer idNotificaciones;

    @Column(nullable = false, length = 45)
    private String titulo;

    @Column(nullable = false, length = 500)
    private String mensaje;

    @Column(nullable = false)
    private boolean leido = false;

    @Column(name = "fecha_envio", nullable = false)
    private LocalDateTime fechaEnvio = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "Citas_id_citas")
    private Cita cita;

    @ManyToOne(optional = false)
    @JoinColumn(name = "TIPONOTIFICACION_id_tipo_notificacion")
    private TipoNotificacion tipo;

    @ManyToOne
    @JoinColumn(name = "PQRS_id_pqrs")
    private Pqrs pqrs;

    @ManyToOne
    @JoinColumn(name = "Usuario_idUsuario")
    private Usuario usuario;

    /** Clase CSS del icono según el tipo. */
    public String getClaseIcono() {
        int t = tipo != null ? tipo.getIdTipoNotificacion() : 1;
        return t == TipoNotificacion.CITA ? "type-cita" : t == TipoNotificacion.ADMINISTRACION ? "type-admin" : "type-pqrs";
    }
}
