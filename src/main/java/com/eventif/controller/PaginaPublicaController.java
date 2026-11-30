package com.eventif.controller;

import com.eventif.service.EventoService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PaginaPublicaController {

    private final EventoService eventoService;

    public PaginaPublicaController(EventoService eventoService) {
        this.eventoService = eventoService;
    }

    @GetMapping("/")
    public String inicio(@RequestParam(required = false) Long categoriaId,
                         @RequestParam(defaultValue = "0") int pagina, Model model) {
        model.addAttribute("eventos", eventoService.listarPublicados(categoriaId, pagina));
        model.addAttribute("categorias", eventoService.listarCategorias());
        model.addAttribute("categoriaSelecionada", categoriaId);
        return "inicio";
    }

    @GetMapping("/eventos/{id}")
    public String detalhesEvento(@PathVariable Long id, Model model, RedirectAttributes mensagens) {
        try {
            model.addAttribute("evento", eventoService.buscarPublicado(id));
            return "eventos/detalhes";
        } catch (EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", "Evento não encontrado ou não publicado.");
            return "redirect:/";
        }
    }
}
