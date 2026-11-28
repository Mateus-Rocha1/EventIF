package com.eventif.repository;

import com.eventif.model.Evento;
import com.eventif.model.StatusEvento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EventoRepository extends JpaRepository<Evento, Long> {
    Page<Evento> findByStatus(StatusEvento status, Pageable pageable);

    Page<Evento> findByStatusAndCategoria_Id(StatusEvento status, Long categoriaId, Pageable pageable);

    Optional<Evento> findByIdAndStatus(Long id, StatusEvento status);

    boolean existsByCategoria_Id(Long categoriaId);
}
