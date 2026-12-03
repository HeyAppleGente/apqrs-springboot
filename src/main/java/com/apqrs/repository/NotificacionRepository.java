package com.apqrs.repository;

import com.apqrs.entity.Notificacion;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface NotificacionRepository extends JpaRepository<Notificacion, Integer> {

    /** Notificaciones para administración: las que no tienen un usuario destinatario. */
    List<Notificacion> findByUsuarioIsNullOrderByFechaEnvioDesc(Pageable pageable);

    long countByUsuarioIsNullAndLeidoFalse();

    @Modifying
    @Query("update Notificacion n set n.leido = true where n.usuario is null and n.leido = false")
    int marcarTodasLeidasParaAdmin();
}
