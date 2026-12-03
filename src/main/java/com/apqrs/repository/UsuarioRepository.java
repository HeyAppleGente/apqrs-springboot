package com.apqrs.repository;

import com.apqrs.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCaseOrDocumento(String correo, String documento);

    /** Para editar: ¿otro usuario distinto ya usa ese correo o documento? */
    @Query("select count(u) > 0 from Usuario u where (lower(u.correo) = lower(:correo) or u.documento = :documento) and u.idUsuario <> :id")
    boolean existeEnOtroUsuario(@Param("correo") String correo, @Param("documento") String documento, @Param("id") Integer id);

    List<Usuario> findByRolIdRolOrderByNombreAscApellidoAsc(Integer idRol);

    @Modifying
    @Query("update Usuario u set u.contrasena = :clave where u.idUsuario = :id")
    int actualizarContrasena(@Param("id") Integer id, @Param("clave") String claveCifrada);
}
