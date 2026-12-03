package com.apqrs.repository;

import com.apqrs.entity.Cita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface CitaRepository extends JpaRepository<Cita, Integer> {

    List<Cita> findAllByOrderByFechaDescHoraDesc();

    List<Cita> findByUsuarioIdUsuarioOrderByFechaDescHoraDesc(Integer idUsuario);

    List<Cita> findByFechaOrderByHoraAsc(LocalDate fecha);

    List<Cita> findByPqrsIsNotNullOrderByFechaAscHoraAsc();

    /** Horas ya ocupadas ese día (las canceladas liberan su horario). */
    @Query("select c.hora from Cita c where c.fecha = :fecha and c.cancelada = false")
    List<LocalTime> horasOcupadas(@Param("fecha") LocalDate fecha);

    /** Citas activas en un rango de fechas (para calcular los cupos libres de un mes). */
    List<Cita> findByFechaBetweenAndCanceladaFalse(LocalDate desde, LocalDate hasta);

    /** Regla: un residente solo puede tener una cita activa por día. */
    boolean existsByUsuarioIdUsuarioAndFechaAndCanceladaFalse(Integer idUsuario, LocalDate fecha);

    boolean existsByUsuarioIdUsuarioAndFechaAndCanceladaFalseAndIdCitasNot(Integer idUsuario, LocalDate fecha, Integer idCitas);

    boolean existsByFechaAndHoraAndCanceladaFalse(LocalDate fecha, LocalTime hora);

    boolean existsByFechaAndHoraAndCanceladaFalseAndIdCitasNot(LocalDate fecha, LocalTime hora, Integer idCitas);

    /** Marca como "ya vistas" las citas nuevas del residente. */
    @Modifying
    @Query("update Cita c set c.notificadaResidente = true where c.usuario.idUsuario = :id and c.notificadaResidente = false")
    int marcarNotificadas(@Param("id") Integer idUsuario);
}
