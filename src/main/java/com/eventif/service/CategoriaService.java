package com.eventif.service;

import com.eventif.dto.CategoriaDto;
import com.eventif.exception.RegraDeNegocioException;
import com.eventif.model.Categoria;
import com.eventif.repository.CategoriaRepository;
import com.eventif.repository.EventoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final EventoRepository eventoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, EventoRepository eventoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.eventoRepository = eventoRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaDto> listar() {
        return categoriaRepository.findAll(Sort.by("nome")).stream()
                .map(CategoriaDto::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoriaDto buscar(Long id) {
        Categoria categoria = categoriaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Categoria não encontrada"));
        return CategoriaDto.toDto(categoria);
    }

    @Transactional
    public CategoriaDto salvar(CategoriaDto dto) {
        Categoria categoria = dto.id() == null
                ? new Categoria()
                : categoriaRepository.findById(dto.id())
                        .orElseThrow(() -> new EntityNotFoundException("Categoria não encontrada"));
        categoria.setNome(dto.nome().trim());
        return CategoriaDto.toDto(categoriaRepository.save(categoria));
    }

    @Transactional
    public void excluir(Long id) {
        Categoria categoria = categoriaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Categoria não encontrada"));
        if (eventoRepository.existsByCategoria_Id(id)) {
            throw new RegraDeNegocioException("Categoria vinculada a eventos não pode ser removida.");
        }
        categoriaRepository.delete(categoria);
    }
}
