package com.eventif.dto;

import com.eventif.model.Evento;
import com.eventif.model.StatusEvento;

import java.time.LocalDate;

public record EventoOrganizadorDto(
        Long id,
        String titulo,
        String local,
        LocalDate dataInicio,
        LocalDate dataFim,
        String nomeCategoria,
        StatusEvento status
) {
    public static EventoOrganizadorDto toDto(Evento evento) {
        return new EventoOrganizadorDto(
                evento.getId(),
                evento.getTitulo(),
                evento.getLocal(),
                evento.getDataInicio(),
                evento.getDataFim(),
                evento.getCategoria().getNome(),
                evento.getStatus()
        );
    }
}
