package com.eventif.dto;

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
}
