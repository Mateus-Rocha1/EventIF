package com.eventif.dto;

import com.eventif.model.Atividade;
import com.eventif.model.TipoAtividade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

public record AtividadeFormDto(
        Long id,
        @NotBlank(message = "Título é obrigatório")
        @Size(max = 255, message = "Título deve ter até 255 caracteres")
        String titulo,
        @NotNull(message = "Tipo é obrigatório")
        TipoAtividade tipo,
        @NotBlank(message = "Ministrante é obrigatório")
        @Size(max = 255, message = "Ministrante deve ter até 255 caracteres")
        String ministrante,
        @NotNull(message = "Início é obrigatório")
        @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
        LocalDateTime inicio,
        @NotNull(message = "Fim é obrigatório")
        @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
        LocalDateTime fim,
        @NotNull(message = "Carga horária é obrigatória")
        @Positive(message = "Carga horária deve ser maior que zero")
        Integer cargaHoraria,
        @NotNull(message = "Número de vagas é obrigatório")
        @Positive(message = "Número de vagas deve ser maior que zero")
        Integer vagas
) {
    public static AtividadeFormDto toDto(Atividade atividade) {
        return new AtividadeFormDto(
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
