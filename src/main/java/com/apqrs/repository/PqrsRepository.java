package com.apqrs.repository;

import com.apqrs.entity.Pqrs;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PqrsRepository extends JpaRepository<Pqrs, Integer> {

    List<Pqrs> findByUsuarioIdUsuarioOrderByFechaRegistroDesc(Integer idUsuario);

    List<Pqrs> findAllByOrderByFechaRegistroDesc();

    @Query("select count(p) from Pqrs p where p.usuario.idUsuario = :id")
    long contarPorUsuario(Integer id);
}
