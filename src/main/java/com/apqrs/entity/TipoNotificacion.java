package com.apqrs.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** 1 = PQRS, 2 = Cita, 3 = Administración. */
@Entity
@Table(name = "TIPONOTIFICACION")
@Getter @Setter
public class TipoNotificacion {

    public static final int PQRS = 1;
    public static final int CITA = 2;
    public static final int ADMINISTRACION = 3;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tipo_notificacion")
    private Integer idTipoNotificacion;

    @Column(name = "nombre_tipo_notificacion", nullable = false, length = 45)
    private String nombre;
}
