package com.eventif.dto;

import java.util.List;

public record AtividadeInscritosDto(
        String tituloEvento,
        String tituloAtividade,
        List<InscritoDto> inscritos
) {
    public record InscritoDto(Long id, String nome, boolean presente) {
    }
}
