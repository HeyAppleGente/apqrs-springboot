package com.apqrs.security;

import com.apqrs.entity.Usuario;
import com.apqrs.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsPasswordService;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Le explica a Spring Security DÓNDE están los usuarios (tu tabla Usuario).
 * También implementa UserDetailsPasswordService: así Spring puede guardar la contraseña
 * ya migrada a BCrypt automáticamente después de un login correcto.
 */
@Service
public class UsuarioDetailsService implements UserDetailsService, UserDetailsPasswordService {

    private final UsuarioRepository usuarios;
    private final LoginAttemptService intentos;

    public UsuarioDetailsService(UsuarioRepository usuarios, LoginAttemptService intentos) {
        this.usuarios = usuarios;
        this.intentos = intentos;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
        Usuario u = usuarios.findByCorreoIgnoreCase(correo.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        // Si el correo está bloqueado por demasiados intentos, la cuenta se marca como "bloqueada".
        return new UsuarioPrincipal(u, intentos.estaBloqueado(correo));
    }

    @Override
    @Transactional
    public UserDetails updatePassword(UserDetails user, String nuevaClaveCifrada) {
        Usuario u = usuarios.findByCorreoIgnoreCase(user.getUsername()).orElseThrow();
        u.setContrasena(nuevaClaveCifrada);
        usuarios.save(u);
        return new UsuarioPrincipal(u, false);
    }
}
