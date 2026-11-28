package com.eventif.dto;

import java.util.List;

public record CertificadoDto(
        String nomeParticipante,
        String tituloEvento,
        List<AtividadeCertificadaDto> atividades,
        long cargaHorariaTotal
) {
    public record AtividadeCertificadaDto(String titulo, Integer cargaHoraria) {
    }
}
