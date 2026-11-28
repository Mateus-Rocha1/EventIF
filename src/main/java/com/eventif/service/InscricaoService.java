package com.eventif.service;

import com.eventif.dto.AtividadeInscritosDto;
import com.eventif.dto.CertificadoDto;
import com.eventif.dto.MinhaInscricaoDto;
import com.eventif.exception.RegraDeNegocioException;
import com.eventif.model.Atividade;
import com.eventif.model.Evento;
import com.eventif.model.Inscricao;
import com.eventif.model.StatusEvento;
import com.eventif.model.Usuario;
import com.eventif.repository.AtividadeRepository;
import com.eventif.repository.InscricaoRepository;
import com.eventif.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class InscricaoService {

    private final InscricaoRepository inscricaoRepository;
    private final AtividadeRepository atividadeRepository;
    private final EventoService eventoService;
    private final UsuarioRepository usuarioRepository;

    public InscricaoService(InscricaoRepository inscricaoRepository, AtividadeRepository atividadeRepository,
                            EventoService eventoService, UsuarioRepository usuarioRepository) {
        this.inscricaoRepository = inscricaoRepository;
        this.atividadeRepository = atividadeRepository;
        this.eventoService = eventoService;
        this.usuarioRepository = usuarioRepository;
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

    @Transactional(readOnly = true)
    public List<MinhaInscricaoDto> listarMinhasInscricoes(Long participanteId) {
        LocalDateTime agora = LocalDateTime.now();
        return inscricaoRepository.findByUsuario_IdOrderByAtividade_InicioAsc(participanteId).stream()
                .map(inscricao -> paraMinhaInscricao(inscricao, agora))
                .toList();
    }

    @Transactional(readOnly = true)
    public CertificadoDto buscarCertificado(Long eventoId, Long participanteId) {
        String tituloEvento = eventoService.buscarTituloEventoEncerrado(eventoId);
        Usuario participante = usuarioRepository.findById(participanteId)
                .orElseThrow(() -> new EntityNotFoundException("Participante não encontrado"));
        List<Inscricao> inscricoesPresentes = inscricaoRepository
                .findByUsuario_IdAndPresenteTrueAndAtividade_Evento_IdOrderByAtividade_InicioAsc(
                        participanteId, eventoId);
        if (inscricoesPresentes.isEmpty()) {
            throw new RegraDeNegocioException("Certificado exige presença em pelo menos uma atividade.");
        }
        List<CertificadoDto.AtividadeCertificadaDto> atividades = inscricoesPresentes.stream()
                .map(inscricao -> new CertificadoDto.AtividadeCertificadaDto(
                        inscricao.getAtividade().getTitulo(), inscricao.getAtividade().getCargaHoraria()))
                .toList();
        long cargaHorariaTotal = atividades.stream().mapToLong(CertificadoDto.AtividadeCertificadaDto::cargaHoraria)
                .sum();
        return new CertificadoDto(participante.getNome(), tituloEvento, atividades, cargaHorariaTotal);
    }

    @Transactional
    public void cancelar(Long inscricaoId, Long participanteId) {
        Inscricao inscricao = inscricaoRepository.findByIdAndUsuario_Id(inscricaoId, participanteId)
                .orElseThrow(() -> new EntityNotFoundException("Inscrição não encontrada."));
        if (!LocalDateTime.now().isBefore(inscricao.getAtividade().getInicio())) {
            throw new RegraDeNegocioException("A inscrição só pode ser cancelada antes do início da atividade.");
        }
        inscricaoRepository.delete(inscricao);
    }

    @Transactional
    public void inscrever(Long eventoId, Long atividadeId, Long participanteId) {
        Atividade atividade = atividadeRepository.buscarParaInscricao(atividadeId)
                .orElseThrow(() -> new EntityNotFoundException("Atividade não encontrada"));
        if (!atividade.getEvento().getId().equals(eventoId)) {
            throw new EntityNotFoundException("Atividade não encontrada");
        }
        if (atividade.getEvento().getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraDeNegocioException("Inscrições aceitas somente em atividades de eventos publicados.");
        }
        if (inscricaoRepository.existsByUsuario_IdAndAtividade_Id(participanteId, atividadeId)) {
            throw new RegraDeNegocioException("Você já está inscrito nesta atividade.");
        }
        if (inscricaoRepository.countByAtividade_Id(atividadeId) >= atividade.getVagas()) {
            throw new RegraDeNegocioException("Não há vagas disponíveis nesta atividade.");
        }

        Usuario participante = usuarioRepository.findById(participanteId)
                .orElseThrow(() -> new EntityNotFoundException("Participante não encontrado"));
        Inscricao inscricao = new Inscricao();
        inscricao.setUsuario(participante);
        inscricao.setAtividade(atividade);
        inscricao.setDataHora(LocalDateTime.now());
        inscricao.setPresente(false);
        inscricaoRepository.save(inscricao);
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

    private MinhaInscricaoDto paraMinhaInscricao(Inscricao inscricao, LocalDateTime agora) {
        Atividade atividade = inscricao.getAtividade();
        Evento evento = atividade.getEvento();
        return new MinhaInscricaoDto(
                inscricao.getId(), evento.getId(), evento.getTitulo(), atividade.getTitulo(),
                atividade.getInicio(), inscricao.isPresente(), agora.isBefore(atividade.getInicio()),
                inscricao.isPresente() && evento.getStatus() == StatusEvento.ENCERRADO
        );
    }
}
