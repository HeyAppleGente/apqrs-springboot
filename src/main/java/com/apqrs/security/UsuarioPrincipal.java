package com.apqrs.security;

import com.apqrs.model.Rol;
import com.apqrs.model.Usuario;
import lombok.Getter;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.List;

/**
 * El "usuario autenticado" que Spring guarda en la sesión.
 * Solo lleva lo mínimo (id, rol); los datos completos se consultan cuando se necesitan.
 */
@Getter
public class UsuarioPrincipal extends User {

    private final Integer idUsuario;
    private final boolean admin;

    public UsuarioPrincipal(Usuario u, boolean bloqueado) {
        super(u.getCorreo(), u.getContrasena(),
                u.isActivo(), true, true, !bloqueado,
                List.of(new SimpleGrantedAuthority(u.getRol().getIdRol() == Rol.ADMINISTRADOR
                        ? "ROLE_ADMIN" : "ROLE_RESIDENTE")));
        this.idUsuario = u.getIdUsuario();
        this.admin = u.getRol().getIdRol() == Rol.ADMINISTRADOR;
    }
}
