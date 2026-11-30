package com.eventif.service;

import com.eventif.exception.RegraDeNegocioException;
import com.eventif.model.RefreshToken;
import com.eventif.model.Usuario;
import com.eventif.repository.RefreshTokenRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenCookieService tokenCookieService;
    private final TokenJWTService tokenJWTService;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository,
                               TokenCookieService tokenCookieService,
                               TokenJWTService tokenJWTService) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.tokenCookieService = tokenCookieService;
        this.tokenJWTService = tokenJWTService;
    }

    @Transactional
    public void tentarRenovarComRefreshToken(HttpServletRequest request, HttpServletResponse response) {
        String refreshTokenString = tokenCookieService.lerRefreshTokenDoCookie(request);
        if (refreshTokenString == null) {
            return;
        }
        try {
            RefreshToken novoRefreshToken = trocaORefreshToken(UUID.fromString(refreshTokenString));
            Usuario usuario = novoRefreshToken.getUsuario();
            String novoAccessToken = tokenJWTService.gerarToken(usuario, Duration.ofMinutes(15));

            response.addHeader(HttpHeaders.SET_COOKIE,
                    tokenCookieService.gerarCookieComToken(novoAccessToken, Duration.ofMinutes(15)).toString());
            response.addHeader(HttpHeaders.SET_COOKIE,
                    tokenCookieService.gerarCookieComRefreshToken(novoRefreshToken.getRefreshToken().toString(), Duration.ofHours(1)).toString());

            if (usuario.isAtivo()) {
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (Exception e) {
            SecurityContextHolder.clearContext();
        }
    }

    @Transactional
    public RefreshToken criarRefreshTokenNoLogin(Usuario usuario) {

        RefreshToken refreshToken = new RefreshToken();

        refreshToken.setRefreshToken(UUID.randomUUID());
        refreshToken.setUsuario(usuario);
        refreshToken.setExpiraEm(LocalDateTime.now().plus(Duration.ofHours(1)));
        refreshToken.setSessaoExpiraEm(LocalDateTime.now().plus(Duration.ofHours(8)));

        refreshTokenRepository.save(refreshToken);

        return refreshToken;
    }

    public RefreshToken trocaORefreshToken(UUID refreshTokenRecebido) {

        RefreshToken refreshToken = refreshTokenRepository.findByRefreshToken(refreshTokenRecebido).orElseThrow(() -> new RegraDeNegocioException("Erro ao renovar token"));

        if (LocalDateTime.now().isAfter(refreshToken.getExpiraEm()) || LocalDateTime.now().isAfter(refreshToken.getSessaoExpiraEm())) {
            refreshTokenRepository.delete(refreshToken);
            throw new RegraDeNegocioException("Sessão expirada");
        }

        refreshToken.setExpiraEm(LocalDateTime.now().plusHours(1));
        refreshToken.setRefreshToken(UUID.randomUUID());
        refreshTokenRepository.save(refreshToken);

        return refreshToken;
    }

    @Transactional
    public void removerRefreshTokenNoLogout(UUID refreshToken) {
        refreshTokenRepository.findByRefreshToken(refreshToken).ifPresent(refreshTokenRepository::delete);
    }
}
