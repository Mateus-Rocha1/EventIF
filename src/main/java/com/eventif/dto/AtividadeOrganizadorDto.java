package com.eventif.dto;

import com.eventif.model.TipoAtividade;

import java.time.LocalDateTime;

public record AtividadeOrganizadorDto(
        Long id,
        String titulo,
        TipoAtividade tipo,
        String ministrante,
        LocalDateTime inicio,
        LocalDateTime fim,
        Integer cargaHoraria,
        Integer vagas
) {
}
