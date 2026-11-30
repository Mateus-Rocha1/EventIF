package com.eventif.dto;

import com.eventif.model.Categoria;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoriaDto(
        Long id,
        @NotBlank(message = "Nome da categoria é obrigatório")
        @Size(max = 255, message = "Nome da categoria deve ter até 255 caracteres")
        String nome
) {
    public static CategoriaDto toDto(Categoria categoria) {
        return new CategoriaDto(categoria.getId(), categoria.getNome());
    }
}
