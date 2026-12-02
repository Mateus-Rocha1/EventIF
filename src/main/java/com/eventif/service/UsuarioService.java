package com.eventif.service;

import com.eventif.exception.RegraDeNegocioException;
import com.eventif.dto.UsuarioResponseDto;
import com.eventif.model.Perfil;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class UsuarioService implements UserDetailsService {

    private static final String PERFIL_ORGANIZADOR = "ROLE_ORGANIZADOR";
    private static final String PERFIL_PARTICIPANTE = "ROLE_PARTICIPANTE";

    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final PasswordEncoder encoder;
    private final TokenCookieService tokenCookieService;
    private final RefreshTokenService refreshTokenService;

    public UsuarioService(UsuarioRepository usuarioRepository, PerfilRepository perfilRepository, PasswordEncoder encoder, TokenCookieService tokenCookieService, RefreshTokenService refreshTokenService) {
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
        this.encoder = encoder;
        this.tokenCookieService = tokenCookieService;
        this.refreshTokenService = refreshTokenService;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return usuarioRepository.findByEmail(email).orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado"));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponseDto> listarUsuarios() {
        return usuarioRepository.findAll(Sort.by("nome")).stream()
                .map(UsuarioResponseDto::toDto)
                .toList();
    }

    @Transactional
    public void alterarPerfilOrganizador(Long id, boolean conceder) {
        Usuario usuario = usuarioRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));
        String nomePerfilDestino = conceder ? PERFIL_ORGANIZADOR : PERFIL_PARTICIPANTE;
        String nomePerfilRemovido = conceder ? PERFIL_PARTICIPANTE : PERFIL_ORGANIZADOR;

        Perfil perfilDestino = perfilRepository.findByNome(nomePerfilDestino)
                .orElseThrow(() -> new EntityNotFoundException("Perfil " + nomePerfilDestino + " não encontrado"));

        List<Perfil> perfis = new ArrayList<>(usuario.getPerfis());
        perfis.removeIf(perfil -> nomePerfilRemovido.equals(perfil.getNome()));
        if (perfis.stream().noneMatch(perfil -> nomePerfilDestino.equals(perfil.getNome()))) {
            perfis.add(perfilDestino);
        }

        usuario.setPerfis(perfis);
        usuarioRepository.save(usuario);
    }

    public void cadastrarParticipante(String email, String senha, String nome) {
        Optional<Usuario> possivelUsuario = usuarioRepository.findByEmail(email);

        if (possivelUsuario.isPresent()) {
            throw new RegraDeNegocioException("Usuário já existe");
        }

        Perfil perfil = perfilRepository.findByNome("ROLE_PARTICIPANTE").orElseThrow(() -> new EntityNotFoundException("Perfil ROLE_PARTICIPANTE não encontrado"));

        Usuario usuario = new Usuario();
        usuario.setEmail(email);
        usuario.setNome(nome);
        usuario.setSenha(encoder.encode(senha));
        usuario.setAtivo(true);
        usuario.setPerfis(List.of(perfil));

        usuarioRepository.save(usuario);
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
