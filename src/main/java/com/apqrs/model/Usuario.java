package com.apqrs.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "Usuario", uniqueConstraints = {
        @UniqueConstraint(name = "uq_usuario_correo", columnNames = "correo"),
        @UniqueConstraint(name = "uq_usuario_documento", columnNames = "documento")
})
@Getter @Setter
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idUsuario")
    private Integer idUsuario;

    @Column(nullable = false, length = 45)
    private String nombre;

    @Column(nullable = false, length = 45)
    private String apellido;

    @Column(nullable = false, length = 45)
    private String documento;

    @Column(nullable = false, length = 45)
    private String telefono;

    @Column(nullable = false, length = 45)
    private String correo;

    /** Siempre guardada cifrada (BCrypt). Nunca se muestra ni se registra en logs. */
    @Column(nullable = false, length = 255)
    private String contrasena;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Rol_idRol")
    private Rol rol;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Tipo_Documento_id_tipo_documento")
    private TipoDocumento tipoDocumento;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Apartamento_id_apartamento")
    private Apartamento apartamento;

    @Column(name = "tipo_ocupante", nullable = false, length = 20)
    private String tipoOcupante = "Propietario";

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_cuenta", nullable = false, length = 20)
    private EstadoCuenta estadoCuenta = EstadoCuenta.ACTIVO;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    // La columna NOTIFICACIONES_id_notificaciones del esquema original no se usa
    // (es una relación circular heredada); por eso no se mapea.

    public String getNombreCompleto() {
        return nombre + (apellido != null ? " " + apellido : "");
    }

    public String getInicial() {
        return nombre == null || nombre.isEmpty() ? "?" : nombre.substring(0, 1).toUpperCase();
    }

    public boolean isAdmin() {
        return rol != null && rol.getIdRol() == Rol.ADMINISTRADOR;
    }

    public boolean isActivo() {
        return estadoCuenta == EstadoCuenta.ACTIVO;
    }

    public boolean isArrendatario() {
        return "Arrendatario".equalsIgnoreCase(tipoOcupante);
    }

    public String getRolEtiqueta() {
        return isAdmin() ? "Administrador" : "Residente";
    }
}
