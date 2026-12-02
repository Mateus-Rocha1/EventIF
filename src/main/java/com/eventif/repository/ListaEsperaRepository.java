package com.eventif.repository;

import com.eventif.model.ListaEspera;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ListaEsperaRepository extends JpaRepository<ListaEspera, Long> {

    boolean existsByUsuario_IdAndAtividade_Id(Long usuarioId, Long atividadeId);

    Optional<ListaEspera> findByUsuario_IdAndAtividade_Id(Long usuarioId, Long atividadeId);

    List<ListaEspera> findByAtividade_IdOrderByDataHoraAscIdAsc(Long atividadeId);
}
