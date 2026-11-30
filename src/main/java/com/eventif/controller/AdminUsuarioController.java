package com.eventif.controller;

import com.eventif.service.UsuarioService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/usuarios")
public class AdminUsuarioController {

    private final UsuarioService usuarioService;

    public AdminUsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarioService.listarUsuarios());
        return "admin/usuarios";
    }

    @PostMapping("/{id}/organizador")
    public String alterarPerfilOrganizador(@PathVariable Long id, @RequestParam("conceder") boolean conceder,
                                           RedirectAttributes mensagens) {
        try {
            usuarioService.alterarPerfilOrganizador(id, conceder);
            mensagens.addFlashAttribute("mensagemSucesso", conceder
                    ? "Perfil de organizador concedido."
                    : "Perfil de organizador removido.");
        } catch (EntityNotFoundException ex) {
            mensagens.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/admin/usuarios";
    }
}
