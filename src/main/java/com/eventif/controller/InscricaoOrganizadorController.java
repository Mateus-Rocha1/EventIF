package com.eventif.controller;

import com.eventif.dto.AtividadeInscritosDto;
import com.eventif.model.Usuario;
import com.eventif.service.InscricaoService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/organizador/eventos/{eventoId}/atividades/{atividadeId}/inscritos")
public class InscricaoOrganizadorController {

    private final InscricaoService inscricaoService;

    public InscricaoOrganizadorController(InscricaoService inscricaoService) {
        this.inscricaoService = inscricaoService;
    }

    @GetMapping
    public String listar(@PathVariable("eventoId") Long eventoId, @PathVariable("atividadeId") Long atividadeId,
                         @AuthenticationPrincipal Usuario organizador, Model model,
                         RedirectAttributes mensagens) {
        try {
            AtividadeInscritosDto atividade = inscricaoService.listarInscritos(
                    eventoId, atividadeId, organizador.getId());
            model.addAttribute("atividade", atividade);
            model.addAttribute("eventoId", eventoId);
            model.addAttribute("atividadeId", atividadeId);
            return "organizador/inscritos";
        } catch (EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/organizador/eventos/" + eventoId + "/atividades";
        }
    }

    @PostMapping("/presencas")
    public String atualizarPresencas(@PathVariable("eventoId") Long eventoId,
                                     @PathVariable("atividadeId") Long atividadeId,
                                     @RequestParam(name = "inscricaoIdsPresentes", required = false)
                                     List<Long> inscricaoIdsPresentes,
                                     @AuthenticationPrincipal Usuario organizador,
                                     RedirectAttributes mensagens) {
        try {
            inscricaoService.atualizarPresencas(eventoId, atividadeId, organizador.getId(), inscricaoIdsPresentes);
            mensagens.addFlashAttribute("mensagemSucesso", "Presenças atualizadas.");
        } catch (EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/organizador/eventos/" + eventoId + "/atividades/" + atividadeId + "/inscritos";
    }
}
