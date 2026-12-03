package com.apqrs.repository;

import com.apqrs.entity.Apartamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApartamentoRepository extends JpaRepository<Apartamento, Integer> {

    /** Spring Data genera el SQL a partir del nombre del método: numero = ? AND bloque.idBloque = ? */
    Optional<Apartamento> findByNumeroAndBloqueIdBloque(String numero, Integer idBloque);
}
