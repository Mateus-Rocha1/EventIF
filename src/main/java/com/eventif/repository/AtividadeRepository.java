package com.eventif.repository;

import com.eventif.model.Atividade;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {
    List<Atividade> findByEvento_IdOrderByInicioAsc(Long eventoId);

    Optional<Atividade> findByIdAndEvento_Id(Long id, Long eventoId);
}
