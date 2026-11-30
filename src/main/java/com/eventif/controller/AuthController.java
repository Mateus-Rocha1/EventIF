package com.eventif.controller;

import com.eventif.dto.CadastroRequestDto;
import com.eventif.dto.LoginRequestDto;
import com.eventif.exception.RegraDeNegocioException;
import com.eventif.service.AutenticacaoService;
import com.eventif.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class AuthController {

    private final UsuarioService usuarioService;
    private final AutenticacaoService autenticacaoService;

    public AuthController(UsuarioService usuarioService, AutenticacaoService autenticacaoService) {
        this.usuarioService = usuarioService;
        this.autenticacaoService = autenticacaoService;
    }

    @GetMapping("/login")
    public String paginaLogin(Model model) {
        model.addAttribute("loginForm", new LoginRequestDto("", ""));
        return "auth/login";
    }

    @PostMapping("/login")
    public String login(@Valid @ModelAttribute("loginForm") LoginRequestDto formulario,
                        BindingResult resultado, HttpServletResponse resposta, RedirectAttributes mensagens) {
        if (resultado.hasErrors()) {
            return "auth/login";
        }
        try {
            List<ResponseCookie> cookies = autenticacaoService.autenticar(formulario.email(), formulario.senha());
            cookies.forEach(cookie -> resposta.addHeader(HttpHeaders.SET_COOKIE, cookie.toString()));
            mensagens.addFlashAttribute("mensagemSucesso", "Sessão iniciada.");
            return "redirect:/";
        } catch (AuthenticationException ex) {
            resultado.reject("login.invalido", "Email ou senha inválidos.");
            return "auth/login";
        }
    }

    @GetMapping("/cadastro")
    public String paginaCadastro(Model model) {
        model.addAttribute("cadastroForm", new CadastroRequestDto("", "", ""));
        return "auth/cadastro";
    }

    @PostMapping("/cadastro")
    public String cadastro(@Valid @ModelAttribute("cadastroForm") CadastroRequestDto formulario,
                           BindingResult resultado, RedirectAttributes mensagens) {
        if (resultado.hasErrors()) {
            return "auth/cadastro";
        }
        try {
            usuarioService.cadastrarParticipante(formulario.email(), formulario.senha(), formulario.nome());
            mensagens.addFlashAttribute("mensagemSucesso", "Conta criada. Entre com seu email e senha.");
            return "redirect:/login";
        } catch (RegraDeNegocioException ex) {
            resultado.rejectValue("email", "cadastro.email.existente", ex.getMessage());
            return "auth/cadastro";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpServletRequest requisicao, HttpServletResponse resposta, RedirectAttributes mensagens) {
        usuarioService.realizarLogout(requisicao)
                .forEach(cookie -> resposta.addHeader(HttpHeaders.SET_COOKIE, cookie.toString()));
        mensagens.addFlashAttribute("mensagemSucesso", "Sessão encerrada.");
        return "redirect:/";
    }
}
