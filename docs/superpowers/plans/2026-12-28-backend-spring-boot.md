# Backend Spring Boot do BetaForge: plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Substituir o Firebase do BetaForge por um backend próprio em Spring Boot.

**Architecture:** API REST em `backend/`, PostgreSQL com migrações Flyway, sessão em cookie com CSRF. O React chama `/api` através do proxy do Vite. Pacotes por funcionalidade em `com.betaforge`: `config`, `auth`, `user`, `project`, `application`, `review`.

**Tech Stack:** Java 25, Spring Boot 4.2.1, Maven (wrapper), Spring Data JPA, Spring Security, Flyway, Spring Mail, PostgreSQL 17, Mailpit, JUnit, MockMvc, Testcontainers.

**Spec:** `docs/superpowers/specs/2026-12-28-backend-spring-boot-design.md`

## Global Constraints
- Ramo `backend-spring-boot`. Sem dependências do Firebase no fim. Base de dados começa vazia.
- `docker compose up` arranca `db`, `backend` (8080) e `mailpit` (8025 web, 1025 SMTP). Frontend com `npm run dev`.
- O aspeto do site não muda; textos da interface continuam em inglês.
- Registo: 18 a 120 anos; password `^(?=.*[A-Z])(?=.*\d).{8,}$`; passwords em BCrypt.
- Sessão: cookie HttpOnly, CSRF por cookie `XSRF-TOKEN` e header `X-XSRF-TOKEN`, expira 1 hora após o login.
- Erros em JSON `{"message": "..."}`: 400 dados inválidos, 401 sem sessão, 403 sem permissão, 404 não existe, 409 conflito, 429 demasiadas tentativas.
- IDs são UUID. Enums em JSON em minúsculas: `player`/`developer`, `pending`/`approved`/`rejected`.
- Testes de integração estendem `IntegrationTest`; comando: `cd backend && ./mvnw test`.
- Cada tarefa: testes a falhar, implementar, testes a passar, commit.

## Review Focus
1. Duas aprovações ao mesmo tempo com uma só chave: só uma passa (tarefa 8).
2. `Ana@X.com ` e `ana@x.com` são a mesma conta (tarefa 2).
3. Link de email usado duas vezes ou expirado: 400 com mensagem clara (tarefas 2 e 4).
4. Candidatura a um projeto sem chaves, por chamada direta à API: 409 (tarefa 8).
5. Projeto com chaves negativas ou não inteiras: 400 (tarefa 6).

---

### Task 1: Base, Docker e lista pública de projetos
**Files:** Create `compose.yaml`, `backend/{pom.xml,mvnw,Dockerfile}`, `backend/src/main/resources/{application.yml,db/migration/V1__schema.sql}`, `project/{Project,ProjectRepository,ProjectController,ProjectResponse}.java`, `config/{SecurityConfig,ApiExceptionHandler}.java`, `user/{User,UserRepository}.java`, `src/test/java/com/betaforge/IntegrationTest.java`, `src/api/client.js`. Modify `vite.config.js`, `src/pages/ExploreProjects.jsx` (só a leitura da lista).
**Interfaces:**
- Produces: `ProjectResponse(UUID id, String name, String platform, int keysAvailable, String systemRequirements, String rewards, LocalDate endDate, String version, UUID developerId, String studioName)`; `studioName` vem do dono ou é `"Independent Developer"`.
- Produces: `ApiException(HttpStatus status, String message)`; `api(path, {method, body})` em `client.js`, que envia cookies e o header CSRF e lança `Error` com `status` e `message`.

`V1__schema.sql` cria todas as tabelas do desenho: `users` (email único), `projects` (`CHECK (keys_available >= 0)`), `favorites` (chave primária jogador+projeto), `applications` (único projeto+jogador), `reviews` (único por candidatura, `rating` 1 a 5), `email_tokens` (hash, tipo, `expires_at`, `used_at`).

- [ ] Gerar o projeto com starters `webmvc`, `data-jpa`, `security`, `validation`, `mail`, `flyway` e Testcontainers PostgreSQL.
- [ ] Teste:
```java
@Test void listaDeProjetosEPublica() throws Exception {
  mvc.perform(get("/api/projects")).andExpect(status().isOk()).andExpect(content().json("[]"));
}
```
- [ ] Ver falhar, implementar `GET /api/projects`, ver passar.
- [ ] Verificar `docker compose up -d && curl localhost:8080/api/projects` devolve `[]`.
- [ ] Ligar a lista do `ExploreProjects` a `api('/projects')`; `npm run build` passa. Commit.

### Task 2: Registo e confirmação de email
**Files:** Create `auth/{AuthController,AuthService,RegisterRequest,EmailToken,EmailTokenRepository,TokenService,MailService}.java`, `AuthRegisterTest.java`.
**Interfaces:**
- `POST /api/auth/register` (`firstName,lastName,email,password,birthdate,profileType,devType,mainProject,studioName`) → 201.
- `POST /api/auth/verify-email {token}` → 204.
- `TokenService.issue(User, TokenType): String` e `consume(String raw, TokenType): User`. Tipos `VERIFY` (24 h) e `RESET` (1 h). Guarda só o SHA-256.

- [ ] Testes: `registoCriaContaPorConfirmarEEnviaEmail` (201, `emailVerified == false`, password guardada começa por `$2`); `recusaMenorDe18`, `recusaPasswordFraca`, `programadorSemProjetoPrincipal` (400); `emailRepetidoComMaiusculasEEspacos` (409, "This email is already registered."); `tokenConfirmaUmaVez` (204, depois 400); `tokenExpirado` (400).
- [ ] Ver falhar, implementar (email normalizado com `trim` e minúsculas; link `http://localhost:5173/verify-email?token=`), ver passar. Commit.

### Task 3: Login, logout e sessão
**Files:** Create `auth/{LoginAttempts,SessionExpiryFilter,CurrentUser}.java`, `user/UserResponse.java`, `AuthLoginTest.java`. Modify `AuthController`, `SecurityConfig`.
**Interfaces:**
- `POST /api/auth/login {email,password}` → `UserResponse`; `POST /api/auth/logout` → 204; `GET /api/auth/me` → `UserResponse` ou 401.
- `UserResponse(id,email,firstName,lastName,birthdate,profileType,devType,studioName,mainProject,discord,hardware{os,cpu,gpu,ram},favoriteProjects)`.
- `CurrentUser.require(): User`.

- [ ] Testes: `loginComEmailPorConfirmar` (403, "Please verify your email before logging in."); `passwordErrada` (401, "Invalid email or password."); `sextaFalhaEm15Minutos` (429); `sessaoExpiraAo1Hora` (com `Clock` de teste a +61 min, `/me` dá 401); `logoutTerminaSessao`; `postSemCsrf` (403).
- [ ] Ver falhar, implementar (o ID de sessão muda no login), ver passar. Commit.

### Task 4: Recuperar password
**Files:** Modify `AuthController`, `AuthService`. Create `PasswordResetTest.java`.
**Interfaces:** `POST /api/auth/forgot-password {email}` → 204 sempre; `POST /api/auth/reset-password {token,password}` → 204.
- [ ] Testes: `emailDesconhecidoResponde204SemEnviar`; `resetTrocaPasswordEConfirmaEmail`; `resetRecusaPasswordFraca` (400); `tokenDeResetUsadoDuasVezes` (400); `resetTerminaSessoesAbertas`.
- [ ] Ver falhar, implementar, ver passar. Commit.

### Task 5: Frontend das contas
**Files:** Create `src/auth/AuthContext.jsx`, `src/pages/{VerifyEmail,ResetPassword}.jsx`, `src/api/client.test.js`. Modify `App.jsx`, `Navbar.jsx`, `SessionTImeOut.jsx`, `Login.jsx`, `Register.jsx`, `ForgotPassword.jsx`, `package.json` (Vitest).
**Interfaces:** `useAuth(): {user, loading, login(email,password), logout()}`; `user` é o `UserResponse`. Rotas `/verify-email` e `/reset-password`.
- [ ] Teste: `client envia X-XSRF-TOKEN num POST` e `erro traz status e message`.
- [ ] Implementar; `SessionTimeout` passa a reagir ao 401 com o aviso atual e navegar para `/login`.
- [ ] `npx vitest run` e `npm run build` passam.
- [ ] Manual: registar, confirmar no Mailpit, entrar, recarregar, sair, recuperar password. Commit.

### Task 6: Perfil, projetos e favoritos (API)
**Files:** Create `user/ProfileController.java`, `project/ProjectRequest.java`, `ProfileProjectTest.java`. Modify `ProjectController`.
**Interfaces:**
- `PUT /api/me/hardware {discord,hardware}`, `PUT /api/me/studio {studioName}`, `DELETE /api/me/studio`, `PUT /api/me/main-project {name}` → `UserResponse`.
- `PUT|DELETE /api/me/favorites/{projectId}` → 204.
- `GET /api/projects/mine`, `POST /api/projects`, `PUT /api/projects/{id}` → `ProjectResponse`.
- [ ] Testes: `jogadorNaoCriaProjeto` (403); `outroProgramadorNaoEdita` (403); `chavesNegativasOuDecimais` (400); `plataformaForaDaLista` (400; válidas: `PC`, `Consola`, `Android`, `iOS`); `versaoVaziaFicaAlphaBeta` (`"Alpha/Beta"`); `programadorNaoMarcaFavorito` (403); `favoritoRepetidoNaoDuplica`.
- [ ] Ver falhar, implementar (tipo de programador: `independent` ou `studio`), ver passar. Commit.

### Task 7: Frontend do perfil e projetos
**Files:** Modify `Profile.jsx`, `ExploreProjects.jsx` (perfil e favoritos).
- [ ] Trocar as chamadas Firebase pelos endpoints da tarefa 6 e por `useAuth`.
- [ ] `npm run build` passa; manual: criar e editar projeto, guardar hardware, marcar favorito e recarregar. Commit.

### Task 8: Candidaturas e chaves (API)
**Files:** Create `application/{Application,ApplicationRepository,ApplicationService,ApplicationController,ApplicationResponse,KeyGenerator}.java`, `ApplicationTest.java`.
**Interfaces:**
- `POST /api/projects/{id}/applications {motivation}` → 201; `GET /api/applications/mine`; `GET /api/applications/received`; `POST /api/applications/{id}/approve|reject`.
- `ApplicationResponse(id,projectId,projectName,platform,playerEmail,motivation,status,keyAssigned,appliedAt,approvedAt,reviewed)`.
- `KeyGenerator.next(): String`, formato `BFORGE-XXXXX-XXXXX` com `SecureRandom`.
- [ ] Testes: `candidaturaDuplicada` (409); `semMotivacao` (400); `semChaves` (409); `programadorNaoSeCandidata` (403); `soODonoAprova` (403); `aprovarDescontaUmaChave`; `aprovarDuasVezes` (409, desconta só uma); `duasAprovacoesEmParaleloComUmaChave` (um 200, um 409, chaves = 0); `jogadorSoVeAsSuas`.
- [ ] Ver falhar, implementar: numa transação, bloquear candidatura e projeto (`PESSIMISTIC_WRITE`) antes de validar. Ver passar. Commit.

### Task 9: Avaliações (API)
**Files:** Create `review/{Review,ReviewRepository,ReviewController,ReviewRequest,ReviewResponse}.java`, `ReviewTest.java`.
**Interfaces:** `POST /api/applications/{id}/review {rating,feedback,bugsReport,cpu,gpu,ram,os,deviceModel}` → 201; `GET /api/applications/{id}/review` → `ReviewResponse(playerEmail,rating,feedback,bugsReport,platform,hardwareSpecs)` para o dono do projeto ou o autor; 404 se ainda não há.
- [ ] Testes: `soCandidaturaAprovada` (409); `depoisDe15Dias` (409); `segundaAvaliacao` (409); `consolaExigeModelo` e `outrasPlataformasExigemCpuGpuRamOs` (400); `bugsVazioFica` (`"No bugs reported."`); `terceiroNaoLe` (403).
- [ ] Ver falhar, implementar (consola quando a plataforma é `Consola`), ver passar. Commit.

### Task 10: Frontend das candidaturas
**Files:** Modify `ExploreProjects.jsx`, `Applications.jsx`, `PlayerKeys.jsx`, `Profile.jsx`.
- [ ] Trocar pelas chamadas das tarefas 8 e 9; carregar só depois de `useAuth().loading` ser falso; consola por `app.platform`.
- [ ] `npm run build` passa; manual: candidatar, aprovar, ver chave, avaliar, ler relatório, recarregando cada página. Commit.

### Task 11: Remover o Firebase
**Files:** Delete `src/firebase/config.js`. Modify `package.json`, `package-lock.json`, `README.md`.
- [ ] `npm uninstall firebase`.
- [ ] `grep -ri firebase src package.json` não devolve nada.
- [ ] README: requisitos, `docker compose up`, `npm run dev`, Mailpit em `http://localhost:8025`, testes.
- [ ] `./mvnw test`, `npx vitest run`, `npm run build` e `npm run lint` passam. Commit.
