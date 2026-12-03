package com.apqrs.repository;

import com.apqrs.entity.Seguimiento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SeguimientoRepository extends JpaRepository<Seguimiento, Integer> {

    List<Seguimiento> findByCitaIdCitasOrderByFechaRegistroAsc(Integer idCita);

    List<Seguimiento> findAllByOrderByFechaRegistroAsc();
}
