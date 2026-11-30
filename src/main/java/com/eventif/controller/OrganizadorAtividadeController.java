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
@RequestMapping("/organizador/eventos")
public class OrganizadorAtividadeController {

    private final AtividadeService atividadeService;
    private final EventoService eventoService;

    public OrganizadorAtividadeController(AtividadeService atividadeService, EventoService eventoService) {
        this.atividadeService = atividadeService;
        this.eventoService = eventoService;
    }

    @GetMapping("/{eventoId}/atividades")
    public String listar(@PathVariable Long eventoId, @AuthenticationPrincipal Usuario organizador,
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

    @GetMapping("/{eventoId}/atividades/nova")
    public String nova(@PathVariable Long eventoId, @AuthenticationPrincipal Usuario organizador,
                       Model model, RedirectAttributes mensagens) {
        try {
            model.addAttribute("evento", eventoService.buscarMeuEvento(eventoId, organizador.getId()));
            model.addAttribute("tiposAtividade", TipoAtividade.values());
            model.addAttribute("form", new AtividadeFormDto(null, "", null, "", null, null, null, null));
            return "organizador/atividade-form";
        } catch (EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/organizador/eventos";
        }
    }

    @GetMapping("/{eventoId}/atividades/{atividadeId}/editar")
    public String editar(@PathVariable Long eventoId, @PathVariable Long atividadeId,
                         @AuthenticationPrincipal Usuario organizador, Model model,
                         RedirectAttributes mensagens) {
        try {
            model.addAttribute("evento", eventoService.buscarMeuEvento(eventoId, organizador.getId()));
            model.addAttribute("tiposAtividade", TipoAtividade.values());
            model.addAttribute("form", atividadeService.buscarParaEdicao(eventoId, atividadeId, organizador.getId()));
            return "organizador/atividade-form";
        } catch (EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/organizador/eventos/" + eventoId + "/atividades";
        }
    }

    @PostMapping("/{eventoId}/atividades/salvar")
    public String salvar(@PathVariable Long eventoId,
                         @Valid @ModelAttribute("form") AtividadeFormDto formulario, BindingResult resultado,
                         @AuthenticationPrincipal Usuario organizador, Model model,
                         RedirectAttributes mensagens) {
        if (resultado.hasErrors()) {
            model.addAttribute("evento", eventoService.buscarMeuEvento(eventoId, organizador.getId()));
            model.addAttribute("tiposAtividade", TipoAtividade.values());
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
            model.addAttribute("evento", eventoService.buscarMeuEvento(eventoId, organizador.getId()));
            model.addAttribute("tiposAtividade", TipoAtividade.values());
            return "organizador/atividade-form";
        }
    }

    @PostMapping("/{eventoId}/atividades/{atividadeId}/excluir")
    public String excluir(@PathVariable Long eventoId, @PathVariable Long atividadeId,
                          @AuthenticationPrincipal Usuario organizador, RedirectAttributes mensagens) {
        try {
            atividadeService.excluir(eventoId, atividadeId, organizador.getId());
            mensagens.addFlashAttribute("mensagemSucesso", "Atividade e suas inscrições foram removidas.");
        } catch (EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/organizador/eventos/" + eventoId + "/atividades";
    }
}
