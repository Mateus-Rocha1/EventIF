package com.eventif.controller;

import com.eventif.exception.RegraDeNegocioException;
import com.eventif.model.Usuario;
import com.eventif.service.InscricaoService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/participante/eventos/{eventoId}/atividades/{atividadeId}")
public class InscricaoParticipanteController {

    private final InscricaoService inscricaoService;

    public InscricaoParticipanteController(InscricaoService inscricaoService) {
        this.inscricaoService = inscricaoService;
    }

    @PostMapping("/inscricao")
    public String inscrever(@PathVariable("eventoId") Long eventoId,
                            @PathVariable("atividadeId") Long atividadeId,
                            @AuthenticationPrincipal Usuario participante,
                            RedirectAttributes mensagens) {
        try {
            inscricaoService.inscrever(eventoId, atividadeId, participante.getId());
            mensagens.addFlashAttribute("mensagemSucesso", "Inscrição realizada.");
        } catch (RegraDeNegocioException | EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/eventos/" + eventoId;
    }
}
