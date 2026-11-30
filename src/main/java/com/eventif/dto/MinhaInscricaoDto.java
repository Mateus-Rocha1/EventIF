package com.eventif.dto;

import com.eventif.model.Atividade;
import com.eventif.model.Evento;
import com.eventif.model.Inscricao;
import com.eventif.model.StatusEvento;

import java.time.LocalDateTime;

public record MinhaInscricaoDto(
        Long id,
        Long eventoId,
        String tituloEvento,
        String tituloAtividade,
        LocalDateTime inicio,
        boolean presente,
        boolean podeCancelar,
        boolean podeEmitirCertificado
) {
    public static MinhaInscricaoDto toDto(Inscricao inscricao, LocalDateTime agora) {
        Atividade atividade = inscricao.getAtividade();
        Evento evento = atividade.getEvento();
        return new MinhaInscricaoDto(
                inscricao.getId(),
                evento.getId(),
                evento.getTitulo(),
                atividade.getTitulo(),
                atividade.getInicio(),
                inscricao.isPresente(),
                agora.isBefore(atividade.getInicio()),
                inscricao.isPresente() && evento.getStatus() == StatusEvento.ENCERRADO
        );
    }
}
