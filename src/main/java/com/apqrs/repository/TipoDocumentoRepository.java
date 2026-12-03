package com.apqrs.repository;

import com.apqrs.entity.TipoDocumento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** JpaRepository ya trae save, findById, findAll, delete, count... sin escribir SQL. */
public interface TipoDocumentoRepository extends JpaRepository<TipoDocumento, Integer> {
    List<TipoDocumento> findAllByOrderByIdTipoDocumentoAsc();
}
