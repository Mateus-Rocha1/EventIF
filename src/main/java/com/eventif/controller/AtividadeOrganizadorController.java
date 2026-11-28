package com.eventif.controller;

import com.eventif.dto.AtividadeFormDto;
import com.eventif.exception.RegraDeNegocioException;
import com.eventif.model.TipoAtividade;
import com.eventif.model.Usuario;
import com.eventif.service.AtividadeService;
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
@RequestMapping("/organizador/eventos/{eventoId}/atividades")
public class AtividadeOrganizadorController {

    private final AtividadeService atividadeService;
    private final EventoService eventoService;

    public AtividadeOrganizadorController(AtividadeService atividadeService, EventoService eventoService) {
        this.atividadeService = atividadeService;
        this.eventoService = eventoService;
    }

    @GetMapping
    public String listar(@PathVariable("eventoId") Long eventoId, @AuthenticationPrincipal Usuario organizador,
                         Model model, RedirectAttributes mensagens) {
        try {
            model.addAttribute("evento", eventoService.buscarMeuEvento(eventoId, organizador.getId()));
            model.addAttribute("atividades", atividadeService.listarDoEvento(eventoId, organizador.getId()));
            return "organizador/atividades";
        } catch (EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/organizador/eventos";
        }
    }

    @GetMapping("/nova")
    public String nova(@PathVariable("eventoId") Long eventoId, @AuthenticationPrincipal Usuario organizador,
                       Model model, RedirectAttributes mensagens) {
        try {
            carregarFormulario(model, eventoId, organizador);
            model.addAttribute("form", new AtividadeFormDto(null, "", null, "", null, null, null, null));
            return "organizador/atividade-form";
        } catch (EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/organizador/eventos";
        }
    }

    @GetMapping("/{atividadeId}/editar")
    public String editar(@PathVariable("eventoId") Long eventoId, @PathVariable("atividadeId") Long atividadeId,
                         @AuthenticationPrincipal Usuario organizador, Model model,
                         RedirectAttributes mensagens) {
        try {
            carregarFormulario(model, eventoId, organizador);
            model.addAttribute("form", atividadeService.buscarParaEdicao(eventoId, atividadeId, organizador.getId()));
            return "organizador/atividade-form";
        } catch (EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/organizador/eventos/" + eventoId + "/atividades";
        }
    }

    @PostMapping("/salvar")
    public String salvar(@PathVariable("eventoId") Long eventoId,
                         @Valid @ModelAttribute("form") AtividadeFormDto formulario, BindingResult resultado,
                         @AuthenticationPrincipal Usuario organizador, Model model,
                         RedirectAttributes mensagens) {
        if (resultado.hasErrors()) {
            carregarFormulario(model, eventoId, organizador);
            return "organizador/atividade-form";
        }
        try {
            atividadeService.salvar(formulario, eventoId, organizador.getId());
            mensagens.addFlashAttribute("mensagemSucesso", formulario.id() == null
                    ? "Atividade criada."
                    : "Atividade atualizada.");
            return "redirect:/organizador/eventos/" + eventoId + "/atividades";
        } catch (RegraDeNegocioException | EntityNotFoundException ex) {
            resultado.reject("atividade.invalida", ex.getMessage());
            carregarFormulario(model, eventoId, organizador);
            return "organizador/atividade-form";
        }
    }

    @PostMapping("/{atividadeId}/excluir")
    public String excluir(@PathVariable("eventoId") Long eventoId, @PathVariable("atividadeId") Long atividadeId,
                          @AuthenticationPrincipal Usuario organizador, RedirectAttributes mensagens) {
        try {
            atividadeService.excluir(eventoId, atividadeId, organizador.getId());
            mensagens.addFlashAttribute("mensagemSucesso", "Atividade e suas inscrições foram removidas.");
        } catch (EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/organizador/eventos/" + eventoId + "/atividades";
    }

    private void carregarEvento(Model model, Long eventoId, Usuario organizador) {
        model.addAttribute("evento", eventoService.buscarMeuEvento(eventoId, organizador.getId()));
    }

    private void carregarFormulario(Model model, Long eventoId, Usuario organizador) {
        carregarEvento(model, eventoId, organizador);
        model.addAttribute("tiposAtividade", TipoAtividade.values());
    }
}
