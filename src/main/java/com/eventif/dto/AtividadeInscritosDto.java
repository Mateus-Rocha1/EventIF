package com.eventif.dto;

import com.eventif.model.Inscricao;

import java.util.List;

public record AtividadeInscritosDto(
        String tituloEvento,
        String tituloAtividade,
        List<InscritoDto> inscritos
) {
    public record InscritoDto(Long id, String nome, boolean presente) {
        public static InscritoDto toDto(Inscricao inscricao) {
            return new InscritoDto(
                    inscricao.getId(),
                    inscricao.getUsuario().getNome(),
                    inscricao.isPresente()
            );
        }
    }
}
