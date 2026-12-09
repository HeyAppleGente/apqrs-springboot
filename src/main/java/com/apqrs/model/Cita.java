package com.apqrs.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Cita presencial agendada por el administrador para un residente (tabla Citas). */
@Entity
@Table(name = "Citas")
@Getter @Setter
public class Cita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_citas")
    private Integer idCitas;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private LocalTime hora;

    @Column(nullable = false, length = 500)
    private String observaciones;

    @Column(nullable = false, length = 500)
    private String respuesta = "";

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_respuesta", nullable = false)
    private LocalDateTime fechaRespuesta;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Usuario_idUsuario")
    private Usuario usuario;

    @ManyToOne(optional = false)
    @JoinColumn(name = "TIPOCITA_id_tipo_cita")
    private TipoCita tipoCita;

    /** Opcional: la PQRS que originó la cita. */
    @ManyToOne
    @JoinColumn(name = "PQRS_id_pqrs")
    private Pqrs pqrs;

    @Column(name = "notificada_residente", nullable = false)
    private boolean notificadaResidente = false;

    @Column(nullable = false)
    private boolean cancelada = false;

    /** null = sin marcar, "Asistio" o "Inasistencia". */
    @Column(length = 20)
    private String asistencia;

    /** Horas mínimas de anticipación para que el residente pueda reprogramar o cancelar. */
    public static final int HORAS_MINIMAS_CAMBIO = 2;

    public boolean isConfirmada() {
        return respuesta != null && !respuesta.isBlank();
    }

    public LocalDateTime getFechaHora() {
        return LocalDateTime.of(fecha, hora);
    }

    /** La cita todavía no ocurre. */
    public boolean isFutura() {
        return fecha != null && hora != null && getFechaHora().isAfter(LocalDateTime.now());
    }

    /** El residente aún puede cambiarla o cancelarla (no cancelada y con la anticipación mínima). */
    public boolean isModificablePorResidente() {
        return !cancelada && fecha != null && hora != null
                && getFechaHora().isAfter(LocalDateTime.now().plusHours(HORAS_MINIMAS_CAMBIO));
    }
}
