package com.eventif.service;

import com.eventif.model.RefreshToken;
import com.eventif.model.Usuario;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
public class AutenticacaoService {

    private final AuthenticationManager authenticationManager;
    private final TokenCookieService tokenCookieService;
    private final TokenJWTService tokenJWTService;
    private final RefreshTokenService refreshTokenService;

    public AutenticacaoService(AuthenticationManager authenticationManager, TokenCookieService tokenCookieService,
                               TokenJWTService tokenJWTService, RefreshTokenService refreshTokenService) {
        this.authenticationManager = authenticationManager;
        this.tokenCookieService = tokenCookieService;
        this.tokenJWTService = tokenJWTService;
        this.refreshTokenService = refreshTokenService;
    }

    public List<ResponseCookie> autenticar(String email, String senha) {
        Authentication autenticacao = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, senha));
        Usuario usuario = (Usuario) autenticacao.getPrincipal();

        String token = tokenJWTService.gerarToken(usuario, Duration.ofMinutes(15));
        RefreshToken refreshToken = refreshTokenService.criarRefreshTokenNoLogin(usuario);
        return List.of(
                tokenCookieService.gerarCookieComToken(token, Duration.ofMinutes(15)),
                tokenCookieService.gerarCookieComRefreshToken(refreshToken.getRefreshToken().toString(), Duration.ofHours(1))
        );
    }
}
