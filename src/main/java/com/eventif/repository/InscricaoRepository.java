package com.eventif.repository;

import com.eventif.model.Inscricao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long> {
    @EntityGraph(attributePaths = "usuario")
    List<Inscricao> findByAtividade_IdOrderByUsuario_NomeAsc(Long atividadeId);

    List<Inscricao> findByAtividade_Id(Long atividadeId);
}
