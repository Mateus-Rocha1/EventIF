package com.eventif.service;

import com.eventif.dto.AtividadeInscritosDto;
import com.eventif.model.Atividade;
import com.eventif.model.Evento;
import com.eventif.model.Inscricao;
import com.eventif.repository.AtividadeRepository;
import com.eventif.repository.InscricaoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class InscricaoService {

    private final InscricaoRepository inscricaoRepository;
    private final AtividadeRepository atividadeRepository;
    private final EventoService eventoService;

    public InscricaoService(InscricaoRepository inscricaoRepository, AtividadeRepository atividadeRepository,
                            EventoService eventoService) {
        this.inscricaoRepository = inscricaoRepository;
        this.atividadeRepository = atividadeRepository;
        this.eventoService = eventoService;
    }

    @Transactional(readOnly = true)
    public AtividadeInscritosDto listarInscritos(Long eventoId, Long atividadeId, Long organizadorId) {
        Evento evento = eventoService.buscarEventoProprio(eventoId, organizadorId);
        Atividade atividade = buscarAtividade(eventoId, atividadeId);
        List<AtividadeInscritosDto.InscritoDto> inscritos = inscricaoRepository
                .findByAtividade_IdOrderByUsuario_NomeAsc(atividadeId).stream()
                .map(this::paraDto)
                .toList();
        return new AtividadeInscritosDto(evento.getTitulo(), atividade.getTitulo(), inscritos);
    }

    @Transactional
    public void atualizarPresencas(Long eventoId, Long atividadeId, Long organizadorId,
                                   List<Long> inscricaoIdsPresentes) {
        eventoService.buscarEventoProprio(eventoId, organizadorId);
        buscarAtividade(eventoId, atividadeId);
        Set<Long> presentes = inscricaoIdsPresentes == null
                ? Set.of()
                : new HashSet<>(inscricaoIdsPresentes);
        inscricaoRepository.findByAtividade_Id(atividadeId)
                .forEach(inscricao -> inscricao.setPresente(presentes.contains(inscricao.getId())));
    }

    private Atividade buscarAtividade(Long eventoId, Long atividadeId) {
        return atividadeRepository.findByIdAndEvento_Id(atividadeId, eventoId)
                .orElseThrow(() -> new EntityNotFoundException("Atividade não encontrada"));
    }

    private AtividadeInscritosDto.InscritoDto paraDto(Inscricao inscricao) {
        return new AtividadeInscritosDto.InscritoDto(
                inscricao.getId(), inscricao.getUsuario().getNome(), inscricao.isPresente()
        );
    }
}
