package com.eventif.dto;

import com.eventif.model.Evento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record EventoFormDto(
        Long id,
        @NotBlank(message = "Título é obrigatório")
        @Size(max = 255, message = "Título deve ter até 255 caracteres")
        String titulo,
        String descricao,
        @NotBlank(message = "Local é obrigatório")
        @Size(max = 255, message = "Local deve ter até 255 caracteres")
        String local,
        @NotNull(message = "Data de início é obrigatória")
        LocalDate dataInicio,
        @NotNull(message = "Data de fim é obrigatória")
        LocalDate dataFim,
        @NotNull(message = "Categoria é obrigatória")
        Long categoriaId
) {
    public static EventoFormDto toDto(Evento evento) {
        return new EventoFormDto(
                evento.getId(),
                evento.getTitulo(),
                evento.getDescricao(),
                evento.getLocal(),
                evento.getDataInicio(),
                evento.getDataFim(),
                evento.getCategoria().getId()
        );
    }
}
