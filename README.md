# EventIF — Sistema de Gestão de Eventos Acadêmicos

O **EventIF** é um sistema web desenvolvido para divulgar eventos acadêmicos (semanas de curso, congressos, jornadas), receber inscrições em atividades, controlar presença e emitir certificados.

> 📄 Para detalhes técnicos sobre o modelo de dados, camadas e segurança, consulte a [Documentação de Arquitetura](docs/arquitetura.md) e a [Documentação de Segurança](docs/segurança.md).

---

## 👥 Integrantes da Equipe

- **Mateus Rocha** — [GitHub](https://github.com/Mateus-Rocha1)
- **Camila Santiago** — [GitHub](https://github.com/Camilay3)

---

## 🎥 Vídeo de Apresentação

- **Link do vídeo:** [Assistir no Google Drive](https://drive.google.com/file/d/1P-UI0kC4RR4tNu6J_R2I4fLvUF_Ewjrx/view)

---

## ⚙️ Pré-requisitos

- **Docker** com **Docker Compose v2** (comando `docker compose`, sem hífen)
- *(Tecnologias contidas nos containers: Java 21, Maven 3.9 e PostgreSQL 16 — não é necessário instalá-los na máquina local).*

---

## 🚀 Passo a Passo para Subir o Projeto

1. Clone o repositório e acesse a pasta do projeto:
   ```bash
   git clone git@github.com:Mateus-Rocha1/EventIF.git
   cd EventIF
   ```
2. Crie o arquivo `.env` a partir do modelo `.env.example`:
   ```bash
   cp .env.example .env
   ```
   E preencha as variáveis de ambiente no `.env` (exemplo para ambiente local/Docker):
   ```env
   #PROFILE

   SPRING_PROFILES_ACTIVE=dev

   #DATABASE

   POSTGRES_DB=eventif
   POSTGRES_USER=eventif
   POSTGRES_PASSWORD=eventif

   #JWT

   JWT_SECRET=eventif-secret-key-dev-2026
   ```
3. Suba o banco de dados e a aplicação com:
   ```bash
   docker compose up --build
   ```

### 🌐 URL de Acesso

| Serviço | Descrição | URL |
| :--- | :--- | :--- |
| **Aplicação Web** | Interface web renderizada no servidor (Thymeleaf) | [http://localhost:8080](http://localhost:8080) |

---

## 🧪 Usuários de Teste (Ambiente de Desenvolvimento)

> ⚠️ **Nota:** Os usuários abaixo e os dados iniciais de exemplo (2 categorias, 2 eventos e 4 atividades) são criados automaticamente pelas migrations repetíveis (`src/main/resources/db/dev/R__INSERT_USUARIOS_TESTE.sql` e `R__SEED_DADOS_EXEMPLO.sql`), executadas quando o perfil `SPRING_PROFILES_ACTIVE=dev` está ativo (`application-dev.properties`). Em produção (`SPRING_PROFILES_ACTIVE=prod`), apenas `classpath:db/migration` é carregado.

| Perfil | Role | E-mail | Senha |
| :--- | :--- | :--- | :--- |
| **Administrador** | `ROLE_ADMIN` | `admin@eventif.com` | `admin123` |
| **Organizador** | `ROLE_ORGANIZADOR` | `organizador@eventif.com` | `org123` |
| **Participante** | `ROLE_PARTICIPANTE` | `participante@eventif.com` | `part123` |

---

## 📂 Estrutura do Projeto

```text
eventif/
├── docs/
│   ├── arquitetura.md                 # Documentação arquitetural e diagrama ER
│   ├── especificação.pdf              # Especificação oficial do projeto
│   └── segurança.md                   # Fluxos de autenticação, JWT, Cookies e CSRF
├── src/
│   ├── main/
│   │   ├── java/com/eventif/
│   │   │   ├── configuracao/security/ # Configuração do Spring Security 6 e filtro JWT
│   │   │   ├── controller/            # Controllers web Spring MVC (Thymeleaf)
│   │   │   ├── dto/                   # Records de requisição e resposta com Bean Validation
│   │   │   ├── exception/             # Exceções de regra de negócio
│   │   │   ├── model/                 # 6 Entidades JPA obrigatórias + RefreshToken + ListaEspera + Enums
│   │   │   ├── repository/            # Interfaces Spring Data JPA
│   │   │   └── service/               # Regras de negócio, JWT, Cookies e Refresh Token
│   │   └── resources/
│   │       ├── db/
│   │       │   ├── migration/             # Scripts SQL de schema e perfis (V1 a V9 — dev e prod)
│   │       │   └── dev/                   # Seeds repetíveis de usuários, categorias, eventos e atividades (R__ — apenas dev)
│   │       ├── static/                    # Arquivos estáticos (CSS, JS, imagens)
│   │       ├── templates/                 # Templates HTML renderizados no servidor (Thymeleaf)
│   │       ├── application.properties     # Configurações comuns do Spring Boot e JPA
│   │       ├── application-dev.properties # Configurações exclusivas de desenvolvimento
│   │       └── application-prod.properties# Configurações exclusivas de produção
│   └── test/                          # Testes automatizados (JUnit e Mockito)
├── .dockerignore
├── .env.example
├── Dockerfile
├── docker-compose.yml
└── pom.xml
```

---

## ✨ Extras Implementados e Status

### Extras Implementados
- **EX01 (lista de espera):** quando as vagas acabam, o participante entra na fila; ao cancelar uma inscrição, o primeiro da fila sem conflito de horário é inscrito automaticamente.
- **EX02 (horários sobrepostos):** a inscrição é recusada se o participante já tem outra atividade no mesmo horário.
- **EX03 (certificado em PDF):** botão "Baixar PDF" na página do certificado (biblioteca OpenPDF).
- **EX04 (testes automatizados):** testes JUnit/Mockito de 7 regras de negócio em `InscricaoServiceTest` (RN03 a RN07, EX01 e EX02).
- **Containerização completa:** `Dockerfile` e `docker-compose.yml` com *healthcheck* no PostgreSQL e volume persistente.
- **Versionamento de banco com Flyway:** migrations separadas por entidade (`V1` a `V9`) com validação estrita do schema (`ddl-auto=validate`).
- **Autenticação Stateless com JWT + Cookies `HttpOnly` + Rotação de Refresh Token + CSRF em Cookie:** proteção contra leitura de token via JavaScript (XSS), proteção contra CSRF sem `HttpSession` e renovação transparente de sessão no filtro de segurança.
- **Auditoria JPA (`@EnableJpaAuditing`):** rastreamento automático de `criadoEm` e `atualizadoEm`.

### O que ficou faltando / Próximas Etapas
- Nenhuma pendência obrigatória. Todos os extras (EX01 a EX04) foram implementados.
