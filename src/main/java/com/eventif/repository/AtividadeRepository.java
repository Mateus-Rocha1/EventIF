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

    // Trava a linha da atividade no banco (SELECT ... FOR UPDATE) até o fim da transação.
    // Assim, duas pessoas se inscrevendo ao mesmo tempo na última vaga não passam juntas:
    // a segunda espera a primeira terminar e já enxerga as vagas atualizadas.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select atividade from Atividade atividade where atividade.id = :atividadeId")
    Optional<Atividade> buscarParaInscricao(@Param("atividadeId") Long atividadeId);
}
