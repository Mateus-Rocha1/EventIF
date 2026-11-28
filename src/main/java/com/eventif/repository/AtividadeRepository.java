package com.eventif.repository;

import com.eventif.model.Atividade;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {
    List<Atividade> findByEvento_IdOrderByInicioAsc(Long eventoId);

    Optional<Atividade> findByIdAndEvento_Id(Long id, Long eventoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select atividade from Atividade atividade where atividade.id = :atividadeId")
    Optional<Atividade> buscarParaInscricao(@Param("atividadeId") Long atividadeId);
}
