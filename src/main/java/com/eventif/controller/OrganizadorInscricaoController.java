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
@RequestMapping("/organizador/eventos")
public class OrganizadorInscricaoController {

    private final InscricaoService inscricaoService;

    public OrganizadorInscricaoController(InscricaoService inscricaoService) {
        this.inscricaoService = inscricaoService;
    }

    @GetMapping("/{eventoId}/atividades/{atividadeId}/inscritos")
    public String listar(@PathVariable Long eventoId, @PathVariable Long atividadeId,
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

    @PostMapping("/{eventoId}/atividades/{atividadeId}/inscritos/presencas")
    public String atualizarPresencas(@PathVariable Long eventoId,
                                     @PathVariable Long atividadeId,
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
