package com.eventif.service;

import com.eventif.dto.EventoPublicoDto;
import com.eventif.model.Atividade;
import com.eventif.model.Evento;
import com.eventif.model.StatusEvento;
import com.eventif.repository.CategoriaRepository;
import com.eventif.repository.EventoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EventoService {

    private static final int TAMANHO_PAGINA = 6;

    private final EventoRepository eventoRepository;
    private final CategoriaRepository categoriaRepository;

    public EventoService(EventoRepository eventoRepository, CategoriaRepository categoriaRepository) {
        this.eventoRepository = eventoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional(readOnly = true)
    public Page<EventoPublicoDto> listarPublicados(Long categoriaId, int pagina) {
        PageRequest paginacao = PageRequest.of(Math.max(pagina, 0), TAMANHO_PAGINA,
                Sort.by(Sort.Order.asc("dataInicio"), Sort.Order.asc("titulo")));
        Page<Evento> eventos = categoriaId == null
                ? eventoRepository.findByStatus(StatusEvento.PUBLICADO, paginacao)
                : eventoRepository.findByStatusAndCategoria_Id(StatusEvento.PUBLICADO, categoriaId, paginacao);
        return eventos.map(this::paraResumoPublico);
    }

    @Transactional(readOnly = true)
    public EventoPublicoDto buscarPublicado(Long id) {
        Evento evento = eventoRepository.findByIdAndStatus(id, StatusEvento.PUBLICADO)
                .orElseThrow(() -> new EntityNotFoundException("Evento não encontrado"));
        List<EventoPublicoDto.AtividadePublicaDto> atividades = evento.getAtividades().stream()
                .map(this::paraAtividadePublica)
                .toList();
        return paraResumoPublico(evento, atividades);
    }

    @Transactional(readOnly = true)
    public List<EventoPublicoDto.CategoriaOpcaoDto> listarCategorias() {
        return categoriaRepository.findAll(Sort.by("nome")).stream()
                .map(categoria -> new EventoPublicoDto.CategoriaOpcaoDto(categoria.getId(), categoria.getNome()))
                .toList();
    }

    private EventoPublicoDto paraResumoPublico(Evento evento) {
        return paraResumoPublico(evento, List.of());
    }

    private EventoPublicoDto paraResumoPublico(Evento evento, List<EventoPublicoDto.AtividadePublicaDto> atividades) {
        return new EventoPublicoDto(
                evento.getId(), evento.getTitulo(), evento.getDescricao(), evento.getLocal(),
                evento.getDataInicio(), evento.getDataFim(), evento.getCategoria().getId(),
                evento.getCategoria().getNome(), atividades
        );
    }

    private EventoPublicoDto.AtividadePublicaDto paraAtividadePublica(Atividade atividade) {
        return new EventoPublicoDto.AtividadePublicaDto(
                atividade.getTitulo(), atividade.getTipo().name(), atividade.getMinistrante(),
                atividade.getInicio(), atividade.getFim(), atividade.getCargaHoraria(), atividade.getVagas()
        );
    }
}
