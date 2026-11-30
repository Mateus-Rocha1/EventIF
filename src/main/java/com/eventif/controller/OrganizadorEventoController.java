package com.eventif.controller;

import com.eventif.dto.EventoFormDto;
import com.eventif.exception.RegraDeNegocioException;
import com.eventif.model.Usuario;
import com.eventif.service.EventoService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/organizador/eventos")
public class OrganizadorEventoController {

    private final EventoService eventoService;

    public OrganizadorEventoController(EventoService eventoService) {
        this.eventoService = eventoService;
    }

    @GetMapping
    public String listar(@AuthenticationPrincipal Usuario organizador, Model model) {
        model.addAttribute("eventos", eventoService.listarMeusEventos(organizador.getId()));
        return "organizador/eventos";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("form", new EventoFormDto(null, "", "", "", null, null, null));
        model.addAttribute("categorias", eventoService.listarCategorias());
        return "organizador/evento-form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, @AuthenticationPrincipal Usuario organizador,
                         Model model, RedirectAttributes mensagens) {
        try {
            model.addAttribute("form", eventoService.buscarMeuEvento(id, organizador.getId()));
            model.addAttribute("categorias", eventoService.listarCategorias());
            return "organizador/evento-form";
        } catch (EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/organizador/eventos";
        }
    }

    @PostMapping("/salvar")
    public String salvar(@Valid @ModelAttribute("form") EventoFormDto formulario, BindingResult resultado,
                         @AuthenticationPrincipal Usuario organizador, Model model,
                         RedirectAttributes mensagens) {
        if (resultado.hasErrors()) {
            model.addAttribute("categorias", eventoService.listarCategorias());
            return "organizador/evento-form";
        }
        try {
            boolean novo = formulario.id() == null;
            eventoService.salvarMeuEvento(formulario, organizador.getId());
            mensagens.addFlashAttribute("mensagemSucesso", novo ? "Evento salvo como rascunho." : "Evento atualizado.");
            return "redirect:/organizador/eventos";
        } catch (RegraDeNegocioException | EntityNotFoundException ex) {
            resultado.reject("evento.invalido", ex.getMessage());
            model.addAttribute("categorias", eventoService.listarCategorias());
            return "organizador/evento-form";
        }
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, @AuthenticationPrincipal Usuario organizador,
                          RedirectAttributes mensagens) {
        try {
            eventoService.excluirMeuEvento(id, organizador.getId());
            mensagens.addFlashAttribute("mensagemSucesso", "Evento e sua programação foram removidos.");
        } catch (EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/{id}/publicar")
    public String publicar(@PathVariable Long id, @AuthenticationPrincipal Usuario organizador,
                           RedirectAttributes mensagens) {
        try {
            eventoService.publicarMeuEvento(id, organizador.getId());
            mensagens.addFlashAttribute("mensagemSucesso", "Evento publicado.");
        } catch (EntityNotFoundException | RegraDeNegocioException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/{id}/encerrar")
    public String encerrar(@PathVariable Long id, @AuthenticationPrincipal Usuario organizador,
                           RedirectAttributes mensagens) {
        try {
            eventoService.encerrarMeuEvento(id, organizador.getId());
            mensagens.addFlashAttribute("mensagemSucesso", "Evento encerrado.");
        } catch (EntityNotFoundException | RegraDeNegocioException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/organizador/eventos";
    }
}
