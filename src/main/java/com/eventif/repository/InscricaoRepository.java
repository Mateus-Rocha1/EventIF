package com.eventif.repository;

import com.eventif.model.Inscricao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long> {
    interface ContagemPorAtividade {
        Long getAtividadeId();

        Long getQuantidade();
    }

    // Carrega o usuário na mesma query, evitando uma consulta extra para cada inscrição (problema N+1).
    @EntityGraph(attributePaths = "usuario")
    List<Inscricao> findByAtividade_IdOrderByUsuario_NomeAsc(Long atividadeId);

    // Carrega a atividade e o evento na mesma query, evitando uma consulta extra para cada inscrição (problema N+1).
    @EntityGraph(attributePaths = {"atividade", "atividade.evento"})
    List<Inscricao> findByUsuario_IdOrderByAtividade_InicioAsc(Long usuarioId);

    // Carrega a atividade na mesma query, evitando uma consulta extra para cada inscrição (problema N+1).
    @EntityGraph(attributePaths = "atividade")
    List<Inscricao> findByUsuario_IdAndPresenteTrueAndAtividade_Evento_IdOrderByAtividade_InicioAsc(
            Long usuarioId, Long eventoId);

    Optional<Inscricao> findByIdAndUsuario_Id(Long id, Long usuarioId);

    List<Inscricao> findByAtividade_Id(Long atividadeId);

    boolean existsByUsuario_IdAndAtividade_Id(Long usuarioId, Long atividadeId);

    long countByAtividade_Id(Long atividadeId);

    // EX02: existe inscrição do usuário em atividade que se sobrepõe ao intervalo [inicio, fim)?
    boolean existsByUsuario_IdAndAtividade_InicioLessThanAndAtividade_FimGreaterThan(
            Long usuarioId, LocalDateTime fim, LocalDateTime inicio);

    @Query("""
            select inscricao.atividade.id as atividadeId, count(inscricao.id) as quantidade
            from Inscricao inscricao
            where inscricao.atividade.id in :atividadeIds
            group by inscricao.atividade.id
            """)
    List<ContagemPorAtividade> contarPorAtividadeIds(@Param("atividadeIds") Collection<Long> atividadeIds);
}
