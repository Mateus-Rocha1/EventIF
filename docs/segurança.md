# Arquitetura de Segurança — EventIF

Este documento descreve o funcionamento completo de **Autenticação** e **Autorização** do sistema **EventIF**, detalhando como o **Spring Security 6**, **JWT (`java-jwt`)**, **Cookies `HttpOnly`**, **Refresh Token** e **CSRF Stateless (`CookieCsrfTokenRepository`)** trabalham juntos na aplicação **Spring MVC + Thymeleaf**.

---

## 1. Visão Geral e Princípios

O EventIF é uma aplicação renderizada no servidor (**Spring MVC + Thymeleaf**). Para manter o servidor **100% Stateless** (`SessionCreationPolicy.STATELESS`) — sem alocar `HttpSession` (`JSESSIONID`) na memória da JVM — e funcionar de forma nativa e segura no navegador:

1. **Senhas com BCrypt:** Toda senha é criptografada com `BCryptPasswordEncoder` antes de ser persistida na tabela `usuarios`.
2. **JWT em Cookie `HttpOnly`:** O Access Token JWT não fica exposto no `localStorage`/`sessionStorage` (prevenindo roubo de token via XSS); ele trafega no cookie `jwt_token_eventif` com flag `HttpOnly` e `SameSite=Lax`.
3. **Refresh Token Rotativo no Banco:** Um segundo cookie `HttpOnly` (`jwt_refresh_token_eventif`) armazena um `UUID` persistido na tabela `refresh_token`, permitindo renovar transparentemente a sessão no `SecurityFilter` quando o Access Token expira e revogá-la no logout.
4. **CSRF Stateless (Double Submit Cookie):** Em vez de usar `HttpSessionCsrfTokenRepository` (que criaria sessão em memória no servidor), o sistema utiliza `CookieCsrfTokenRepository`, armazenando o token CSRF no cookie `XSRF-TOKEN` e validando-o contra o campo `_csrf` injetado automaticamente nos formulários Thymeleaf.

---

## 2. Componentes da Camada de Segurança

| Classe | Pacote | Responsabilidade |
| :--- | :--- | :--- |
| `SecurityConfiguration` | `com.eventif.configuracao.security` | Configura o `SecurityFilterChain` (política `STATELESS`, `CookieCsrfTokenRepository`, regras de autorização por URL e redirecionamento para `/login`), além dos beans `BCryptPasswordEncoder` e `AuthenticationManager`. |
| `SecurityFilter` | `com.eventif.configuracao.security` | Filtro `OncePerRequestFilter` executado antes do `UsernamePasswordAuthenticationFilter`. Lê o cookie `jwt_token_eventif`, valida o JWT (ou renova automaticamente via `jwt_refresh_token_eventif`), busca o `Usuario` ativo no banco e popula o `SecurityContextHolder`. |
| `Usuario` / `Perfil` | `com.eventif.model` | Implementam `UserDetails` e `GrantedAuthority` (`ROLE_PARTICIPANTE`, `ROLE_ORGANIZADOR`, `ROLE_ADMIN`). |
| `UsuarioService` | `com.eventif.service` | Implementa `UserDetailsService` (`loadUserByUsername` buscando por `email`), cadastro de participante, gerenciamento de perfil de organizador e logout. |
| `AutenticacaoService` | `com.eventif.service` | Orquestra o login: autentica via `AuthenticationManager`, gera o JWT e o `RefreshToken`, e devolve os `ResponseCookie`s. |
| `TokenJWTService` | `com.eventif.service` | Assina e valida tokens JWT com algoritmo **HMAC256** (`jwt.secret`), emissor `eventif-auth` e `subject` igual ao e-mail do usuário. |
| `TokenCookieService` | `com.eventif.service` | Constrói, lê e limpa os cookies `jwt_token_eventif` e `jwt_refresh_token_eventif`. |
| `RefreshTokenService` | `com.eventif.service` | Cria, valida expiração, rotaciona o `UUID` a cada renovação e remove o registro no logout. |

---

## 3. Anatomia dos Cookies Utilizados

O sistema trabalha com três cookies no navegador:

| Nome do Cookie | Origem | `HttpOnly` | `SameSite` | `Path` | Duração (`Max-Age`) | Finalidade |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `jwt_token_eventif` | `TokenCookieService` | `true` | `Lax` | `/` | **15 minutos** | Carrega o **Access Token JWT** enviado automaticamente nas requisições da aplicação. |
| `jwt_refresh_token_eventif` | `TokenCookieService` | `true` | `Lax` | `/` | **1 hora** | Carrega o **UUID do Refresh Token** para renovação transparente da sessão quando o Access Token de 15 minutos expira. |
| `XSRF-TOKEN` | `CookieCsrfTokenRepository` | `true` | `Lax` (padrão) | `/` | Sessão do navegador | Carrega o token **CSRF** (padrão *Double Submit Cookie*) para validação de submissões `POST` dos formulários Thymeleaf sem criar `HttpSession` no servidor. |

> **Nota sobre `Secure`:** A propriedade `app.cookies.secure` controla a flag `Secure` dos cookies de autenticação (`false` em desenvolvimento HTTP local; `true` quando servido via HTTPS em produção).

---

## 4. Fluxos de Autenticação

### 4.1. Fluxo de Login (`POST /login`)

```mermaid
sequenceDiagram
    actor U as Usuário (Navegador)
    participant C as AuthController
    participant AS as AutenticacaoService
    participant AM as AuthenticationManager + UsuarioService
    participant JWT as TokenJWTService
    participant RT as RefreshTokenService
    participant CS as TokenCookieService

    U->>C: POST /login (email, senha, _csrf)
    C->>AS: autenticar(email, senha)
    AS->>AM: authenticate(UsernamePasswordAuthenticationToken)
    AM->>AM: loadUserByUsername(email) + BCryptPasswordEncoder.matches()
    AM-->>AS: Authentication (Principal = Usuario)
    AS->>JWT: gerarToken(usuario, 15 min)
    JWT-->>AS: tokenJWT (HMAC256, sub=email)
    AS->>RT: criarRefreshTokenNoLogin(usuario)
    RT-->>AS: RefreshToken (UUID, expiraEm=+1h, sessaoExpiraEm=+8h)
    AS->>CS: gerarCookieComToken() + gerarCookieComRefreshToken()
    CS-->>C: List<ResponseCookie>
    C-->>U: Set-Cookie: jwt_token_eventif & jwt_refresh_token_eventif (Redirect 302 -> /)
```

1. O usuário submete `email` e `senha` no formulário `/login`.
2. O `AuthenticationManager` chama `UsuarioService.loadUserByUsername(email)` e confere o hash BCrypt da senha.
3. O `TokenJWTService` gera um JWT assinado com `HMAC256`, válido por **15 minutos**.
4. O `RefreshTokenService` grava um registro na tabela `refresh_token` com validade individual de **1 hora** (`expiraEm`) e teto máximo de sessão de **8 horas** (`sessaoExpiraEm`).
5. O controller adiciona os dois cabeçalhos `Set-Cookie` na resposta HTTP e redireciona para `/`.

---

### 4.2. Fluxo de Requisição Autenticada e Renovação Transparente (`SecurityFilter`)

Em cada requisição subsequente a qualquer rota do sistema:

```mermaid
sequenceDiagram
    actor U as Usuário (Navegador)
    participant SF as SecurityFilter
    participant CS as TokenCookieService
    participant JWT as TokenJWTService
    participant RT as RefreshTokenService
    participant UR as UsuarioRepository
    participant SC as SecurityContextHolder

    U->>SF: Requisição HTTP (Cookies)
    SF->>CS: lerTokenDoCookie(request)
    alt Access Token presente e válido
        SF->>JWT: getSubject(tokenJWT)
        JWT-->>SF: email
        SF->>UR: findByEmail(email)
        UR-->>SF: Usuario (com perfis)
        SF->>SC: setAuthentication(UsernamePasswordAuthenticationToken)
    else Access Token ausente ou expirado
        SF->>RT: tentarRenovarComRefreshToken(request, response)
        RT->>CS: lerRefreshTokenDoCookie(request)
        alt Refresh Token presente e dentro da validade (1h / 8h)
            RT->>RT: trocaORefreshToken(uuid)
            RT->>JWT: gerarToken(usuario, 15 min)
            RT-->>U: Set-Cookie: novos jwt_token_eventif e jwt_refresh_token_eventif
            RT->>SC: setAuthentication(UsernamePasswordAuthenticationToken)
        else Refresh Token ausente ou expirado
            RT->>SC: clearContext()
        end
    end
    SF->>SF: filterChain.doFilter(request, response)
```

1. O `SecurityFilter` extrai o valor do cookie `jwt_token_eventif`.
2. Se existir e for válido, recupera o `Usuario` ativo do banco pelo `email` (`subject`) e registra suas `authorities` (`ROLE_PARTICIPANTE`, `ROLE_ORGANIZADOR`, `ROLE_ADMIN`) no `SecurityContextHolder`.
3. Se o Access Token de 15 minutos tiver expirado (contexto ainda sem autenticação), o `SecurityFilter` delega para `RefreshTokenService.tentarRenovarComRefreshToken(request, response)`:
   - Se `agora > expiraEm` (mais de 1h de inatividade) **ou** `agora > sessaoExpiraEm` (mais de 8h desde o login inicial), o registro é apagado do banco e o contexto é limpo.
   - Caso válido, aplica **Refresh Token Rotation**: gera um **novo `UUID`**, estende `expiraEm` em mais 1 hora (mantendo o limite absoluto `sessaoExpiraEm` original de 8h), envia os novos cookies na resposta HTTP e autentica o usuário no `SecurityContextHolder` sem interromper a navegação.

---

### 4.3. Fluxo de Logout (`POST /logout`)

1. Ao clicar em *"Sair"* no cabeçalho (`templates/fragments/layout.html`), o formulário envia `POST /logout` (o filtro de logout padrão de `HttpSession` do Spring Security fica desabilitado com `.logout(logout -> logout.disable())` para que a rota seja processada pelo `AuthController.logout`).
2. O `UsuarioService.realizarLogout(request)` lê o cookie `jwt_refresh_token_eventif` e remove o registro correspondente da tabela `refresh_token` no PostgreSQL.
3. Retorna dois cookies com valor vazio (`""`) e `Max-Age=0`, instruindo o navegador a apagar imediatamente `jwt_token_eventif` e `jwt_refresh_token_eventif`.

---

## 5. Proteção CSRF Stateless (`CookieCsrfTokenRepository`)

Como o navegador anexa cookies automaticamente em submissões de formulários HTML (`<form method="post">`), o sistema mantém a proteção contra **Cross-Site Request Forgery (CSRF)** ativa sem abrir mão da arquitetura Stateless:

1. **Repositório em Cookie (Double Submit Cookie) e Estratégia Stateless:**
   Configurado em `SecurityConfiguration` com:
   ```java
   .csrf(csrf -> csrf
           .csrfTokenRepository(new CookieCsrfTokenRepository())
           .sessionAuthenticationStrategy((authentication, request, response) -> {}))
   ```
   - O `sessionAuthenticationStrategy` vazio impede que o `SessionManagementFilter` apague o cookie `XSRF-TOKEN` a cada requisição autenticada pelo `SecurityFilter` (como requisições de arquivos estáticos `/css/**`), mantendo o cookie `XSRF-TOKEN` estável durante a navegação stateless.
2. **Integração Automática com o Thymeleaf:**
   - Ao renderizar qualquer página que contenha `<form th:action="@{...}" method="post">`, o Spring Security gera um token CSRF, envia-o no cookie `XSRF-TOKEN` e o processador do Thymeleaf insere automaticamente o campo oculto:
     ```html
     <input type="hidden" name="_csrf" value="..." />
     ```
   - Quando o usuário envia o formulário, o navegador envia tanto o cookie `XSRF-TOKEN` quanto o campo `_csrf` no corpo do `POST`. O `CsrfFilter` compara os dois valores sem precisar de `HttpSession` no servidor.

---

## 6. Autorização e Controle de Acesso

A autorização ocorre em três níveis complementares:

### 6.1. Autorização por Rota (`SecurityFilterChain`)
Definida em `SecurityConfiguration`:
- **Públicas (`permitAll`):**
  - `/error` (qualquer método HTTP)
  - `GET /`, `GET /eventos/**`, `GET /login`, `GET /cadastro` e arquivos estáticos (`/css/**`, `/js/**`, `/images/**`, `/favicon.ico`)
  - `POST /login`, `POST /cadastro`
- **Participante (`hasRole("PARTICIPANTE")`):**
  - `/participante/**` (inscrição em atividades, listagem de *"Minhas inscrições"*, cancelamento, lista de espera e emissão de certificado em HTML ou PDF)
- **Organizador (`hasRole("ORGANIZADOR")`):**
  - `/organizador/**` (gestão dos próprios eventos, atividades e registro de presença)
- **Administrador (`hasRole("ADMIN")`):**
  - `/admin/**` (gestão de categorias e concessão/remoção do perfil de organizador)
- **Demais rotas (`anyRequest().authenticated()`):**
  - Exigem usuário autenticado (como `POST /logout`).

> **Tratamento de Não Autenticados (`exceptionHandling`):**
> - Requisições sem autenticação a rotas protegidas são redirecionadas automaticamente para `/login` (`LoginUrlAuthenticationEntryPoint`).

### 6.2. Autorização por Dono do Recurso na Camada de Serviço (Requisitos RS05 e RS06)
Esconder botões na interface não substitui validação no servidor:
- **Organizador (`EventoService`, `AtividadeService`, `InscricaoService`):** Todo método que consulta, edita, publica, encerra, exclui ou registra presença em um evento/atividade valida se o evento pertence ao organizador autenticado (`eventoRepository.findByIdAndOrganizador_Id(id, organizadorId)`). Caso um organizador tente acessar ou alterar um evento de outro organizador trocando o `id` na URL, é lançado `AccessDeniedException`, interceptado pelo `ExceptionTranslationFilter` do Spring Security resultando em **`403 Forbidden`** (RS05).
- **Participante (`InscricaoService`):** O ID do participante é sempre obtido do `@AuthenticationPrincipal Usuario` autenticado no `SecurityContext` (nunca de parâmetros do formulário), garantindo que um participante só visualize, cancele ou emita certificado das próprias inscrições (RS06).

### 6.3. Renderização Condicional na Interface (`thymeleaf-extras-springsecurity6`)
No fragmento de navegação (`templates/fragments/layout.html`) e na página de detalhes do evento (`templates/eventos/detalhes.html`), a diretiva `sec:authorize` adapta os menus conforme o perfil autenticado (RS07):
- `sec:authorize="isAnonymous()"` $\rightarrow$ exibe links *"Entrar"*, *"Criar conta"* e *"Entre para se inscrever"*.
- `sec:authorize="isAuthenticated()"` $\rightarrow$ exibe o e-mail do usuário (`sec:authentication="name"`) e o botão *"Sair"*.
- `sec:authorize="hasRole('PARTICIPANTE')"` $\rightarrow$ exibe *"Minhas inscrições"* e os botões *"Inscrever-se"* e *"Entrar na lista de espera"*.
- `sec:authorize="hasRole('ORGANIZADOR')"` $\rightarrow$ exibe *"Meus eventos"*.
- `sec:authorize="hasRole('ADMIN')"` $\rightarrow$ exibe *"Categorias"* e *"Usuários"*.
