package com.eventif.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record EventoPublicoDto(
        Long id,
        String titulo,
        String descricao,
        String local,
        LocalDate dataInicio,
        LocalDate dataFim,
        Long categoriaId,
        String nomeCategoria,
        List<AtividadePublicaDto> atividades
) {
    public record AtividadePublicaDto(
            Long id,
            String titulo,
            String tipo,
            String ministrante,
            LocalDateTime inicio,
            LocalDateTime fim,
            Integer cargaHoraria,
            long vagasRestantes
    ) {
    }

    public record CategoriaOpcaoDto(Long id, String nome) {
    }
}
