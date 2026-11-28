package com.eventif.service;

import com.eventif.exception.RegraDeNegocioException;
import com.eventif.dto.UsuarioResponseDto;
import com.eventif.model.Perfil;
import com.eventif.model.RefreshToken;
import com.eventif.model.Usuario;
import com.eventif.repository.PerfilRepository;
import com.eventif.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class UsuarioService implements UserDetailsService {

    private static final String PERFIL_ORGANIZADOR = "ROLE_ORGANIZADOR";

    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final PasswordEncoder encoder;
    private final TokenCookieService tokenCookieService;
    private final TokenJWTService tokenJWTService;
    private final RefreshTokenService refreshTokenService;

    public UsuarioService(UsuarioRepository usuarioRepository, PerfilRepository perfilRepository, PasswordEncoder encoder, TokenCookieService tokenCookieService, TokenJWTService tokenJWTService, RefreshTokenService refreshTokenService) {
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
        this.encoder = encoder;
        this.tokenCookieService = tokenCookieService;
        this.tokenJWTService = tokenJWTService;
        this.refreshTokenService = refreshTokenService;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado"));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponseDto> listarUsuarios() {
        return usuarioRepository.findAll(Sort.by("nome")).stream()
                .map(UsuarioResponseDto::toDto)
                .toList();
    }

    @Transactional
    public void alterarPerfilOrganizador(Long id, boolean conceder) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));
        Perfil perfilOrganizador = perfilRepository.findByNome(PERFIL_ORGANIZADOR)
                .orElseThrow(() -> new EntityNotFoundException("Perfil ROLE_ORGANIZADOR não encontrado"));
        List<Perfil> perfis = new ArrayList<>(usuario.getPerfis());
        boolean possuiPerfil = perfis.stream().anyMatch(perfil -> PERFIL_ORGANIZADOR.equals(perfil.getNome()));

        if (conceder && !possuiPerfil) {
            perfis.add(perfilOrganizador);
        } else if (!conceder && possuiPerfil) {
            perfis.removeIf(perfil -> PERFIL_ORGANIZADOR.equals(perfil.getNome()));
        } else {
            return;
        }

        usuario.setPerfis(perfis);
        usuarioRepository.save(usuario);
    }

    public void cadastrarParticipante(String email, String senha, String nome) {
        Optional<Usuario> possivelUsuario = usuarioRepository.findByEmail(email);

        if (possivelUsuario.isPresent()) {
            throw new RegraDeNegocioException("Usuário já existe");
        }

        Perfil perfil = perfilRepository.findByNome("ROLE_PARTICIPANTE")
                .orElseThrow(() -> new EntityNotFoundException("Perfil ROLE_PARTICIPANTE não encontrado"));

        Usuario usuario = new Usuario();
        usuario.setEmail(email);
        usuario.setNome(nome);
        usuario.setSenha(encoder.encode(senha));
        usuario.setAtivo(true);
        usuario.setPerfis(List.of(perfil));

        usuarioRepository.save(usuario);
    }

    public void cadastrarOrganizador(String email, String senha, String nome) {
        Optional<Usuario> possivelUsuario = usuarioRepository.findByEmail(email);

        if (possivelUsuario.isPresent()) {
            throw new RegraDeNegocioException("Usuário já existe");
        }

        Perfil perfil = perfilRepository.findByNome("ROLE_ORGANIZADOR")
                .orElseThrow(() -> new EntityNotFoundException("Perfil ROLE_ORGANIZADOR não encontrado"));

        Usuario usuario = new Usuario();
        usuario.setEmail(email);
        usuario.setNome(nome);
        usuario.setSenha(encoder.encode(senha));
        usuario.setAtivo(true);
        usuario.setPerfis(List.of(perfil));

        usuarioRepository.save(usuario);
    }

    public void cadastrarAdmin(String email, String senha, String nome) {
        Optional<Usuario> possivelUsuario = usuarioRepository.findByEmail(email);

        if (possivelUsuario.isPresent()) {
            throw new RegraDeNegocioException("Usuário já existe");
        }

        Perfil perfil = perfilRepository.findByNome("ROLE_ADMIN")
                .orElseThrow(() -> new EntityNotFoundException("Perfil ROLE_ADMIN não encontrado"));

        Usuario usuario = new Usuario();
        usuario.setEmail(email);
        usuario.setNome(nome);
        usuario.setSenha(encoder.encode(senha));
        usuario.setAtivo(true);
        usuario.setPerfis(List.of(perfil));

        usuarioRepository.save(usuario);
    }

    public List<ResponseCookie> refresh(HttpServletRequest httpServletRequest) {

        String refreshTokenString = tokenCookieService.lerRefreshTokenDoCookie(httpServletRequest);

        if (refreshTokenString == null) {
            throw new RegraDeNegocioException("Refresh token não encontrado");
        }

        RefreshToken novoRefreshToken = refreshTokenService.trocaORefreshToken(UUID.fromString(refreshTokenString));
        ResponseCookie cookieRefreshToken = tokenCookieService.gerarCookieComRefreshToken(novoRefreshToken.getRefreshToken().toString(), Duration.ofHours(1));

        String acessToken = tokenJWTService.gerarToken(novoRefreshToken.getUsuario(), Duration.ofMinutes(15));
        ResponseCookie cookieAcessToken = tokenCookieService.gerarCookieComToken(acessToken, Duration.ofMinutes(15));

        List<ResponseCookie> cookies = new ArrayList<>();
        cookies.add(cookieAcessToken);
        cookies.add(cookieRefreshToken);
        return cookies;
    }

    @Transactional
    public List<ResponseCookie> realizarLogout(HttpServletRequest httpServletRequest) {
        String refreshTokenString = tokenCookieService.lerRefreshTokenDoCookie(httpServletRequest);
        if (refreshTokenString != null) {
            refreshTokenService.removerRefreshTokenNoLogout(UUID.fromString(refreshTokenString));
        }

        ResponseCookie cookieAcessTokenLimpo = tokenCookieService.limparTokenDoCookie();
        ResponseCookie cookieRefreshTokenLimpo = tokenCookieService.limparRefreshTokenDoCookie();

        List<ResponseCookie> cookies = new ArrayList<>();
        cookies.add(cookieAcessTokenLimpo);
        cookies.add(cookieRefreshTokenLimpo);
        return cookies;
    }
}
