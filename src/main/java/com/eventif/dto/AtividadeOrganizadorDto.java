package com.eventif.dto;

import com.eventif.model.Atividade;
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
    public static AtividadeOrganizadorDto toDto(Atividade atividade) {
        return new AtividadeOrganizadorDto(
                atividade.getId(),
                atividade.getTitulo(),
                atividade.getTipo(),
                atividade.getMinistrante(),
                atividade.getInicio(),
                atividade.getFim(),
                atividade.getCargaHoraria(),
                atividade.getVagas()
        );
    }
}
