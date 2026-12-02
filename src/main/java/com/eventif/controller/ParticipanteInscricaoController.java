package com.eventif.controller;

import com.eventif.exception.RegraDeNegocioException;
import com.eventif.model.Usuario;
import com.eventif.service.CertificadoPdfService;
import com.eventif.service.InscricaoService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/participante")
public class ParticipanteInscricaoController {

    private final InscricaoService inscricaoService;
    private final CertificadoPdfService certificadoPdfService;

    public ParticipanteInscricaoController(InscricaoService inscricaoService, CertificadoPdfService certificadoPdfService) {
        this.inscricaoService = inscricaoService;
        this.certificadoPdfService = certificadoPdfService;
    }

    @PostMapping("/eventos/{eventoId}/atividades/{atividadeId}/inscricao")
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

    @PostMapping("/eventos/{eventoId}/atividades/{atividadeId}/lista-espera")
    public String entrarNaListaEspera(@PathVariable("eventoId") Long eventoId,
                                      @PathVariable("atividadeId") Long atividadeId,
                                      @AuthenticationPrincipal Usuario participante,
                                      RedirectAttributes mensagens) {
        try {
            inscricaoService.entrarNaListaEspera(eventoId, atividadeId, participante.getId());
            mensagens.addFlashAttribute("mensagemSucesso", "Você entrou na lista de espera. Se uma vaga abrir, a inscrição será feita automaticamente.");
        } catch (RegraDeNegocioException | EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/eventos/" + eventoId;
    }

    @PostMapping("/eventos/{eventoId}/atividades/{atividadeId}/lista-espera/sair")
    public String sairDaListaEspera(@PathVariable("eventoId") Long eventoId,
                                    @PathVariable("atividadeId") Long atividadeId,
                                    @AuthenticationPrincipal Usuario participante,
                                    RedirectAttributes mensagens) {
        try {
            inscricaoService.sairDaListaEspera(atividadeId, participante.getId());
            mensagens.addFlashAttribute("mensagemSucesso", "Você saiu da lista de espera.");
        } catch (RegraDeNegocioException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/eventos/" + eventoId;
    }

    @GetMapping("/inscricoes")
    public String listarMinhasInscricoes(@AuthenticationPrincipal Usuario participante, Model model) {
        model.addAttribute("inscricoes", inscricaoService.listarMinhasInscricoes(participante.getId()));
        return "participante/inscricoes";
    }

    @PostMapping("/inscricoes/{inscricaoId}/cancelar")
    public String cancelar(@PathVariable("inscricaoId") Long inscricaoId,
                           @AuthenticationPrincipal Usuario participante, RedirectAttributes mensagens) {
        try {
            inscricaoService.cancelar(inscricaoId, participante.getId());
            mensagens.addFlashAttribute("mensagemSucesso", "Inscrição cancelada.");
        } catch (RegraDeNegocioException | EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/participante/inscricoes";
    }

    @GetMapping("/certificados/{eventoId}")
    public String certificado(@PathVariable("eventoId") Long eventoId,
                              @AuthenticationPrincipal Usuario participante,
                              Model model, RedirectAttributes mensagens) {
        try {
            model.addAttribute("certificado", inscricaoService.buscarCertificado(eventoId, participante.getId()));
            model.addAttribute("eventoId", eventoId);
            return "participante/certificado";
        } catch (RegraDeNegocioException | EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/participante/inscricoes";
        }
    }

    @GetMapping("/certificados/{eventoId}/pdf")
    public Object certificadoPdf(@PathVariable("eventoId") Long eventoId,
                                 @AuthenticationPrincipal Usuario participante,
                                 RedirectAttributes mensagens) {
        try {
            byte[] pdf = certificadoPdfService.gerar(inscricaoService.buscarCertificado(eventoId, participante.getId()));
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment().filename("certificado-eventif.pdf").build().toString())
                    .body(pdf);
        } catch (RegraDeNegocioException | EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/participante/inscricoes";
        }
    }
}
