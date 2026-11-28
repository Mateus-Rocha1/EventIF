package com.eventif.controller;

import com.eventif.dto.CadastroRequestDto;
import com.eventif.dto.LoginRequestDto;
import com.eventif.dto.UsuarioResponseDto;
import com.eventif.model.Usuario;
import com.eventif.service.AutenticacaoService;
import com.eventif.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UsuarioService usuarioService;
    private final AutenticacaoService autenticacaoService;

    public AuthController(UsuarioService usuarioService, AutenticacaoService autenticacaoService) {
        this.usuarioService = usuarioService;
        this.autenticacaoService = autenticacaoService;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(@RequestAttribute("_csrf") CsrfToken token) {
        return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
    }

    @PostMapping("/login")
    public ResponseEntity<Void> login(@RequestBody @Valid LoginRequestDto dto) {
        List<ResponseCookie> cookies = autenticacaoService.autenticar(dto.email(), dto.senha());
        return ResponseEntity
                .status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, cookies.get(0).toString())
                .header(HttpHeaders.SET_COOKIE, cookies.get(1).toString())
                .build();
    }

    @PostMapping("/cadastro-participante")
    public ResponseEntity<Void> cadastroParticipante(@RequestBody @Valid CadastroRequestDto dto) {
        usuarioService.cadastrarParticipante(dto.email(), dto.senha(), dto.nome());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest httpServletRequest) {
        List<ResponseCookie> cookies = usuarioService.realizarLogout(httpServletRequest);
        return ResponseEntity
                .status(HttpStatus.NO_CONTENT)
                .header(HttpHeaders.SET_COOKIE, cookies.get(0).toString())
                .header(HttpHeaders.SET_COOKIE, cookies.get(1).toString())
                .build();
    }

    @GetMapping("/me")
    public ResponseEntity<UsuarioResponseDto> getUsuarioLogado(@AuthenticationPrincipal Usuario usuarioLogado) {
        UsuarioResponseDto dto = UsuarioResponseDto.toDto(usuarioLogado);
        return ResponseEntity.status(HttpStatus.OK).body(dto);
    }

    @PostMapping("/refresh")
    public ResponseEntity<Void> refresh(HttpServletRequest httpServletRequest) {
        List<ResponseCookie> cookies = usuarioService.refresh(httpServletRequest);

        return ResponseEntity
                .status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, cookies.get(0).toString())
                .header(HttpHeaders.SET_COOKIE, cookies.get(1).toString())
                .build();
    }
}
