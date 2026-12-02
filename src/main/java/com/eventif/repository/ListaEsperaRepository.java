package com.eventif.repository;

import com.eventif.model.ListaEspera;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ListaEsperaRepository extends JpaRepository<ListaEspera, Long> {

    boolean existsByUsuario_IdAndAtividade_Id(Long usuarioId, Long atividadeId);

    Optional<ListaEspera> findByUsuario_IdAndAtividade_Id(Long usuarioId, Long atividadeId);

    List<ListaEspera> findByAtividade_IdOrderByDataHoraAscIdAsc(Long atividadeId);

    @Query("select le.atividade.id from ListaEspera le where le.usuario.id = :usuarioId and le.atividade.evento.id = :eventoId")
    List<Long> findAtividadeIdsNaListaEspera(@Param("usuarioId") Long usuarioId, @Param("eventoId") Long eventoId);
}
