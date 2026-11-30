package com.eventif.service;

import com.eventif.dto.AtividadeFormDto;
import com.eventif.dto.AtividadeOrganizadorDto;
import com.eventif.exception.RegraDeNegocioException;
import com.eventif.model.Atividade;
import com.eventif.model.Evento;
import com.eventif.repository.AtividadeRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AtividadeService {

    private final AtividadeRepository atividadeRepository;
    private final EventoService eventoService;

    public AtividadeService(AtividadeRepository atividadeRepository, EventoService eventoService) {
        this.atividadeRepository = atividadeRepository;
        this.eventoService = eventoService;
    }

    @Transactional(readOnly = true)
    public List<AtividadeOrganizadorDto> listarDoEvento(Long eventoId, Long organizadorId) {
        eventoService.buscarEventoProprio(eventoId, organizadorId);
        return atividadeRepository.findByEvento_IdOrderByInicioAsc(eventoId).stream()
                .map(AtividadeOrganizadorDto::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public AtividadeFormDto buscarParaEdicao(Long eventoId, Long atividadeId, Long organizadorId) {
        eventoService.buscarEventoProprio(eventoId, organizadorId);
        Atividade atividade = atividadeRepository.findByIdAndEvento_Id(atividadeId, eventoId)
                .orElseThrow(() -> new EntityNotFoundException("Atividade não encontrada"));
        return AtividadeFormDto.toDto(atividade);
    }

    @Transactional
    public void salvar(AtividadeFormDto dto, Long eventoId, Long organizadorId) {
        Evento evento = eventoService.buscarEventoProprio(eventoId, organizadorId);

        if (!dto.fim().isAfter(dto.inicio())) {
            throw new RegraDeNegocioException("Fim da atividade deve ser posterior ao início.");
        }
        if (dto.inicio().toLocalDate().isBefore(evento.getDataInicio())
                || dto.fim().toLocalDate().isAfter(evento.getDataFim())) {
            throw new RegraDeNegocioException("Atividade deve ocorrer dentro do período do evento.");
        }

        Atividade atividade = dto.id() == null
                ? new Atividade()
                : atividadeRepository.findByIdAndEvento_Id(dto.id(), eventoId)
                        .orElseThrow(() -> new EntityNotFoundException("Atividade não encontrada"));
        atividade.setEvento(evento);
        atividade.setTitulo(dto.titulo().trim());
        atividade.setTipo(dto.tipo());
        atividade.setMinistrante(dto.ministrante().trim());
        atividade.setInicio(dto.inicio());
        atividade.setFim(dto.fim());
        atividade.setCargaHoraria(dto.cargaHoraria());
        atividade.setVagas(dto.vagas());
        atividadeRepository.save(atividade);
    }

    @Transactional
    public void excluir(Long eventoId, Long atividadeId, Long organizadorId) {
        eventoService.buscarEventoProprio(eventoId, organizadorId);
        Atividade atividade = atividadeRepository.findByIdAndEvento_Id(atividadeId, eventoId)
                .orElseThrow(() -> new EntityNotFoundException("Atividade não encontrada"));
        atividadeRepository.delete(atividade);
    }
}
