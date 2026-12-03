package com.apqrs.repository;

import com.apqrs.entity.TipoCita;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** JpaRepository ya trae save, findById, findAll, delete, count... sin escribir SQL. */
public interface TipoCitaRepository extends JpaRepository<TipoCita, Integer> {
    List<TipoCita> findAllByOrderByIdTipoCitaAsc();
}
