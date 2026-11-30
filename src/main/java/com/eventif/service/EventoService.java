package com.eventif.service;

import com.eventif.dto.EventoFormDto;
import com.eventif.dto.EventoOrganizadorDto;
import com.eventif.dto.EventoPublicoDto;
import com.eventif.exception.RegraDeNegocioException;
import com.eventif.model.Atividade;
import com.eventif.model.Categoria;
import com.eventif.model.Evento;
import com.eventif.model.StatusEvento;
import com.eventif.model.Usuario;
import com.eventif.repository.CategoriaRepository;
import com.eventif.repository.EventoRepository;
import com.eventif.repository.InscricaoRepository;
import com.eventif.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class EventoService {

    private static final int TAMANHO_PAGINA = 6;

    private final EventoRepository eventoRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;
    private final InscricaoRepository inscricaoRepository;

    public EventoService(EventoRepository eventoRepository, CategoriaRepository categoriaRepository,
                         UsuarioRepository usuarioRepository, InscricaoRepository inscricaoRepository) {
        this.eventoRepository = eventoRepository;
        this.categoriaRepository = categoriaRepository;
        this.usuarioRepository = usuarioRepository;
        this.inscricaoRepository = inscricaoRepository;
    }

    @Transactional(readOnly = true)
    public Page<EventoPublicoDto> listarPublicados(Long categoriaId, int pagina) {
        PageRequest paginacao = PageRequest.of(Math.max(pagina, 0), TAMANHO_PAGINA,
                Sort.by(Sort.Order.asc("dataInicio"), Sort.Order.asc("titulo")));
        Page<Evento> eventos = categoriaId == null
                ? eventoRepository.findByStatus(StatusEvento.PUBLICADO, paginacao)
                : eventoRepository.findByStatusAndCategoria_Id(StatusEvento.PUBLICADO, categoriaId, paginacao);
        return eventos.map(EventoPublicoDto::toDto);
    }

    @Transactional(readOnly = true)
    public EventoPublicoDto buscarPublicado(Long id) {
        Evento evento = eventoRepository.findByIdAndStatus(id, StatusEvento.PUBLICADO)
                .orElseThrow(() -> new EntityNotFoundException("Evento não encontrado"));
        List<Atividade> atividadesEvento = evento.getAtividades();
        Map<Long, Long> inscricoesPorAtividade = new HashMap<>();
        if (!atividadesEvento.isEmpty()) {
            List<Long> atividadeIds = atividadesEvento.stream().map(Atividade::getId).toList();
            inscricaoRepository.contarPorAtividadeIds(atividadeIds).forEach(contagem ->
                    inscricoesPorAtividade.put(contagem.getAtividadeId(), contagem.getQuantidade()));
        }
        List<EventoPublicoDto.AtividadePublicaDto> atividades = atividadesEvento.stream()
                .map(atividade -> EventoPublicoDto.AtividadePublicaDto.toDto(
                        atividade, inscricoesPorAtividade.getOrDefault(atividade.getId(), 0L)))
                .toList();
        return EventoPublicoDto.toDto(evento, atividades);
    }

    @Transactional(readOnly = true)
    public List<EventoPublicoDto.CategoriaOpcaoDto> listarCategorias() {
        return categoriaRepository.findAll(Sort.by("nome")).stream()
                .map(EventoPublicoDto.CategoriaOpcaoDto::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EventoOrganizadorDto> listarMeusEventos(Long organizadorId) {
        return eventoRepository.findByOrganizador_IdOrderByDataInicioAsc(organizadorId).stream()
                .map(EventoOrganizadorDto::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public EventoFormDto buscarMeuEvento(Long id, Long organizadorId) {
        Evento evento = buscarEventoProprio(id, organizadorId);
        return EventoFormDto.toDto(evento);
    }

    @Transactional
    public void salvarMeuEvento(EventoFormDto dto, Long organizadorId) {
        Evento evento;
        if (dto.id() == null) {
            Usuario organizador = usuarioRepository.findById(organizadorId)
                    .orElseThrow(() -> new EntityNotFoundException("Organizador não encontrado"));
            evento = new Evento();
            evento.setOrganizador(organizador);
            evento.setStatus(StatusEvento.RASCUNHO);
        } else {
            evento = buscarEventoProprio(dto.id(), organizadorId);
        }
        if (dto.dataFim().isBefore(dto.dataInicio())) {
            throw new RegraDeNegocioException("Data de fim deve ser igual ou posterior à data de início.");
        }
        Categoria categoria = categoriaRepository.findById(dto.categoriaId())
                .orElseThrow(() -> new EntityNotFoundException("Categoria não encontrada"));

        evento.setTitulo(dto.titulo().trim());
        evento.setDescricao(dto.descricao());
        evento.setLocal(dto.local().trim());
        evento.setDataInicio(dto.dataInicio());
        evento.setDataFim(dto.dataFim());
        evento.setCategoria(categoria);
        eventoRepository.save(evento);
    }

    @Transactional
    public void excluirMeuEvento(Long id, Long organizadorId) {
        eventoRepository.delete(buscarEventoProprio(id, organizadorId));
    }

    @Transactional
    public void publicarMeuEvento(Long id, Long organizadorId) {
        Evento evento = buscarEventoProprio(id, organizadorId);
        if (evento.getStatus() != StatusEvento.RASCUNHO) {
            throw new RegraDeNegocioException("Somente eventos em rascunho podem ser publicados.");
        }
        evento.setStatus(StatusEvento.PUBLICADO);
    }

    @Transactional
    public void encerrarMeuEvento(Long id, Long organizadorId) {
        Evento evento = buscarEventoProprio(id, organizadorId);
        if (evento.getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraDeNegocioException("Somente eventos publicados podem ser encerrados.");
        }
        evento.setStatus(StatusEvento.ENCERRADO);
    }

    @Transactional(readOnly = true)
    public String buscarTituloEventoEncerrado(Long id) {
        Evento evento = eventoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Evento não encontrado"));
        if (evento.getStatus() != StatusEvento.ENCERRADO) {
            throw new RegraDeNegocioException("Certificado disponível somente para eventos encerrados.");
        }
        return evento.getTitulo();
    }

    @Transactional(readOnly = true)
    public Evento buscarEventoProprio(Long id, Long organizadorId) {
        return eventoRepository.findByIdAndOrganizador_Id(id, organizadorId)
                .orElseGet(() -> {
                    if (eventoRepository.existsById(id)) {
                        throw new AccessDeniedException("Acesso negado ao evento.");
                    }
                    throw new EntityNotFoundException("Evento não encontrado");
                });
    }
}
