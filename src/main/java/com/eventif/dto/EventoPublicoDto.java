package com.eventif.dto;

import com.eventif.model.Atividade;
import com.eventif.model.Categoria;
import com.eventif.model.Evento;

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
    public static EventoPublicoDto toDto(Evento evento) {
        return toDto(evento, List.of());
    }

    public static EventoPublicoDto toDto(Evento evento, List<AtividadePublicaDto> atividades) {
        return new EventoPublicoDto(
                evento.getId(),
                evento.getTitulo(),
                evento.getDescricao(),
                evento.getLocal(),
                evento.getDataInicio(),
                evento.getDataFim(),
                evento.getCategoria().getId(),
                evento.getCategoria().getNome(),
                atividades
        );
    }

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
        public static AtividadePublicaDto toDto(Atividade atividade, long inscricoes) {
            return new AtividadePublicaDto(
                    atividade.getId(),
                    atividade.getTitulo(),
                    atividade.getTipo().name(),
                    atividade.getMinistrante(),
                    atividade.getInicio(),
                    atividade.getFim(),
                    atividade.getCargaHoraria(),
                    Math.max(0L, atividade.getVagas() - inscricoes)
            );
        }
    }

    public record CategoriaOpcaoDto(Long id, String nome) {
        public static CategoriaOpcaoDto toDto(Categoria categoria) {
            return new CategoriaOpcaoDto(categoria.getId(), categoria.getNome());
        }
    }
}
