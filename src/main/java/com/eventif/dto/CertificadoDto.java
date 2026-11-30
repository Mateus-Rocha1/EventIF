package com.eventif.dto;

import com.eventif.model.Inscricao;

import java.util.List;

public record CertificadoDto(
        String nomeParticipante,
        String tituloEvento,
        List<AtividadeCertificadaDto> atividades,
        long cargaHorariaTotal
) {
    public record AtividadeCertificadaDto(String titulo, Integer cargaHoraria) {
        public static AtividadeCertificadaDto toDto(Inscricao inscricao) {
            return new AtividadeCertificadaDto(
                    inscricao.getAtividade().getTitulo(),
                    inscricao.getAtividade().getCargaHoraria()
            );
        }
    }
}
