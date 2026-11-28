package com.eventif.dto;

import java.time.LocalDateTime;

public record MinhaInscricaoDto(
        Long id,
        Long eventoId,
        String tituloEvento,
        String tituloAtividade,
        LocalDateTime inicio,
        boolean presente,
        boolean podeCancelar,
        boolean podeEmitirCertificado
) {
}
