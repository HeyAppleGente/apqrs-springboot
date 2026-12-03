package com.apqrs.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Tabla Rol: 1 = Administrador, 2 = Residente. */
@Entity
@Table(name = "Rol")
@Getter @Setter
public class Rol {

    public static final int ADMINISTRADOR = 1;
    public static final int RESIDENTE = 2;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idRol")
    private Integer idRol;

    @Column(name = "nombre_rol", nullable = false, length = 45)
    private String nombreRol;
}
