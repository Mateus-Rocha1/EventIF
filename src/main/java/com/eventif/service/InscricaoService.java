package com.eventif.service;

import com.eventif.dto.AtividadeInscritosDto;
import com.eventif.dto.CertificadoDto;
import com.eventif.dto.MinhaInscricaoDto;
import com.eventif.exception.RegraDeNegocioException;
import com.eventif.model.Atividade;
import com.eventif.model.Evento;
import com.eventif.model.Inscricao;
import com.eventif.model.ListaEspera;
import com.eventif.model.StatusEvento;
import com.eventif.model.Usuario;
import com.eventif.repository.AtividadeRepository;
import com.eventif.repository.InscricaoRepository;
import com.eventif.repository.ListaEsperaRepository;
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
    private final ListaEsperaRepository listaEsperaRepository;

    public InscricaoService(InscricaoRepository inscricaoRepository, AtividadeRepository atividadeRepository, EventoService eventoService, UsuarioRepository usuarioRepository, ListaEsperaRepository listaEsperaRepository) {
        this.inscricaoRepository = inscricaoRepository;
        this.atividadeRepository = atividadeRepository;
        this.eventoService = eventoService;
        this.usuarioRepository = usuarioRepository;
        this.listaEsperaRepository = listaEsperaRepository;
    }

    @Transactional(readOnly = true)
    public Set<Long> listarAtividadesNaListaEspera(Long eventoId, Long participanteId) {
        if (participanteId == null) {
            return Set.of();
        }
        return Set.copyOf(listaEsperaRepository.findAtividadeIdsNaListaEspera(participanteId, eventoId));
    }

    @Transactional(readOnly = true)
    public AtividadeInscritosDto listarInscritos(Long eventoId, Long atividadeId, Long organizadorId) {
        Evento evento = eventoService.buscarEventoProprio(eventoId, organizadorId);
        Atividade atividade = atividadeRepository.findByIdAndEvento_Id(atividadeId, eventoId).orElseThrow(() -> new EntityNotFoundException("Atividade não encontrada"));

        List<AtividadeInscritosDto.InscritoDto> inscritos = inscricaoRepository
                .findByAtividade_IdOrderByUsuario_NomeAsc(atividadeId).stream()
                .map(AtividadeInscritosDto.InscritoDto::toDto)
                .toList();

        return new AtividadeInscritosDto(evento.getTitulo(), atividade.getTitulo(), inscritos);
    }

    @Transactional
    public void atualizarPresencas(Long eventoId, Long atividadeId, Long organizadorId, List<Long> inscricaoIdsPresentes) {
        eventoService.buscarEventoProprio(eventoId, organizadorId);
        atividadeRepository.findByIdAndEvento_Id(atividadeId, eventoId).orElseThrow(() -> new EntityNotFoundException("Atividade não encontrada"));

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
                .map(inscricao -> MinhaInscricaoDto.toDto(inscricao, agora))
                .toList();
    }

    @Transactional(readOnly = true)
    public CertificadoDto buscarCertificado(Long eventoId, Long participanteId) {
        String tituloEvento = eventoService.buscarTituloEventoEncerrado(eventoId);
        Usuario participante = usuarioRepository.findById(participanteId).orElseThrow(() -> new EntityNotFoundException("Participante não encontrado"));

        List<Inscricao> inscricoesPresentes = inscricaoRepository
                .findByUsuario_IdAndPresenteTrueAndAtividade_Evento_IdOrderByAtividade_InicioAsc(participanteId, eventoId);

        if (inscricoesPresentes.isEmpty()) {
            throw new RegraDeNegocioException("Certificado exige presença em pelo menos uma atividade.");
        }

        List<CertificadoDto.AtividadeCertificadaDto> atividades = inscricoesPresentes.stream()
                .map(CertificadoDto.AtividadeCertificadaDto::toDto)
                .toList();

        long cargaHorariaTotal = atividades.stream().mapToLong(CertificadoDto.AtividadeCertificadaDto::cargaHoraria)
                .sum();

        return new CertificadoDto(participante.getNome(), tituloEvento, atividades, cargaHorariaTotal);
    }

    @Transactional
    public void cancelar(Long inscricaoId, Long participanteId) {
        Inscricao inscricao = inscricaoRepository.findByIdAndUsuario_Id(inscricaoId, participanteId).orElseThrow(() -> new EntityNotFoundException("Inscrição não encontrada."));

        if (!LocalDateTime.now().isBefore(inscricao.getAtividade().getInicio())) {
            throw new RegraDeNegocioException("A inscrição só pode ser cancelada antes do início da atividade.");
        }
        Atividade atividade = atividadeRepository.buscarParaInscricao(inscricao.getAtividade().getId())
                .orElseThrow(() -> new EntityNotFoundException("Atividade não encontrada"));
        inscricaoRepository.delete(inscricao);
        inscricaoRepository.flush();

        long vagasLivres = atividade.getVagas() - inscricaoRepository.countByAtividade_Id(atividade.getId());
        for (ListaEspera entrada : listaEsperaRepository.findByAtividade_IdOrderByDataHoraAscIdAsc(atividade.getId())) {
            if (vagasLivres <= 0) {
                break;
            }
            if (inscricaoRepository.existsByUsuario_IdAndAtividade_InicioLessThanAndAtividade_FimGreaterThan(
                    entrada.getUsuario().getId(), atividade.getFim(), atividade.getInicio())) {
                continue;
            }

            Inscricao promovida = new Inscricao();
            promovida.setUsuario(entrada.getUsuario());
            promovida.setAtividade(atividade);
            promovida.setDataHora(LocalDateTime.now());
            promovida.setPresente(false);
            inscricaoRepository.save(promovida);
            listaEsperaRepository.delete(entrada);
            vagasLivres--;
        }
    }

    @Transactional
    public void entrarNaListaEspera(Long eventoId, Long atividadeId, Long participanteId) {
        Atividade atividade = atividadeRepository.buscarParaInscricao(atividadeId).orElseThrow(() -> new EntityNotFoundException("Atividade não encontrada"));

        if (!atividade.getEvento().getId().equals(eventoId)) {
            throw new EntityNotFoundException("Atividade não encontrada");
        }
        if (atividade.getEvento().getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraDeNegocioException("Lista de espera disponível somente para eventos publicados.");
        }
        if (inscricaoRepository.existsByUsuario_IdAndAtividade_Id(participanteId, atividadeId)) {
            throw new RegraDeNegocioException("Você já está inscrito nesta atividade.");
        }
        if (listaEsperaRepository.existsByUsuario_IdAndAtividade_Id(participanteId, atividadeId)) {
            throw new RegraDeNegocioException("Você já está na lista de espera desta atividade.");
        }
        if (inscricaoRepository.countByAtividade_Id(atividadeId) < atividade.getVagas()) {
            throw new RegraDeNegocioException("Ainda há vagas disponíveis, faça a inscrição diretamente.");
        }

        Usuario participante = usuarioRepository.findById(participanteId).orElseThrow(() -> new EntityNotFoundException("Participante não encontrado"));

        ListaEspera entrada = new ListaEspera();
        entrada.setUsuario(participante);
        entrada.setAtividade(atividade);
        entrada.setDataHora(LocalDateTime.now());
        listaEsperaRepository.save(entrada);
    }

    @Transactional
    public void sairDaListaEspera(Long atividadeId, Long participanteId) {
        ListaEspera entrada = listaEsperaRepository.findByUsuario_IdAndAtividade_Id(participanteId, atividadeId)
                .orElseThrow(() -> new RegraDeNegocioException("Você não está na lista de espera desta atividade."));
        listaEsperaRepository.delete(entrada);
    }

    @Transactional
    public void inscrever(Long eventoId, Long atividadeId, Long participanteId) {
        Atividade atividade = atividadeRepository.buscarParaInscricao(atividadeId).orElseThrow(() -> new EntityNotFoundException("Atividade não encontrada"));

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

        if (inscricaoRepository.existsByUsuario_IdAndAtividade_InicioLessThanAndAtividade_FimGreaterThan(
                participanteId, atividade.getFim(), atividade.getInicio())) {
            throw new RegraDeNegocioException("Você já está inscrito em outra atividade neste mesmo horário.");
        }

        Usuario participante = usuarioRepository.findById(participanteId).orElseThrow(() -> new EntityNotFoundException("Participante não encontrado"));

        Inscricao inscricao = new Inscricao();
        inscricao.setUsuario(participante);
        inscricao.setAtividade(atividade);
        inscricao.setDataHora(LocalDateTime.now());
        inscricao.setPresente(false);

        inscricaoRepository.save(inscricao);
    }
}
