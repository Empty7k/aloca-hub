# AlocaHub

AlocaHub é uma API para organizar o recrutamento e a alocação de profissionais de TI. Ela reúne autenticação JWT com controle de acesso por perfil (RBAC), catálogos auxiliares (com importação CSV) e o núcleo de negócio (**empresas**, **candidatos**, **colaboradores** e **alocações**).

## O que está disponível

### Autenticação, usuários e auditoria (LGPD)

| Rota | Acesso | Operações |
| --- | --- | --- |
| `POST /auth/login` | Público | Autentica usuário e retorna `accessToken` (JWT) + `refreshToken` |
| `POST /auth/refresh` | Público | Rotaciona `refreshToken` e emite novo par de tokens (com detecção de reuso) |
| `POST /auth/logout` | Público | Revoga o `refreshToken` informado |
| `GET /auth/me` | Autenticado | Retorna o perfil do usuário autenticado |
| `PATCH /auth/me/senha` | Autenticado | Altera a senha do usuário autenticado e revoga sessões anteriores |
| `/auth/usuarios` | `ADMIN` | CRUD completo (`POST`, `GET` paginado com filtros, `GET /{id}`, `PUT /{id}`, `DELETE /{id}`) |
| `GET /auditoria` | `ADMIN` | Consulta a trilha imutável de auditoria LGPD (filtros `recurso`, `acao`, `usuarioId`) |

A API usa Spring Security + OAuth2 Resource Server (JWT HS256), refresh tokens opacos armazenados apenas como hash SHA-256, BCrypt, rastreabilidade (`criado_por`/`atualizado_por`), CORS configurável, cabeçalhos de segurança HTTP (`X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy`, `Permissions-Policy`) e *rate limiting* por IP.

### Domínio principal (Core)

| Módulo | Rota | Operações |
| --- | --- | --- |
| Empresas | `/empresas` | CRUD completo com UUID, validação real de CNPJ, filtro por nome e exclusão lógica |
| Candidatos | `/candidatos` | CRUD completo com UUID, vínculo com trilha/curso/instituição/linguagens, filtro por nome/status e exclusão lógica |
| Colaboradores | `/colaboradores` | CRUD completo com UUID, cargo/trilha/linguagens, conversão automática de candidato para `CONTRATADO` e exclusão lógica |
| Alocações | `/alocacoes` | CRUD completo, validação temporal de capacidade ≤ 100% (*sweep-line* entre `ATIVA` e `PLANEJADA`), `PATCH /alocacoes/{id}/ativar`, sincronização automática de status (`ALOCADO`/`DISPONIVEL`) e `PATCH /alocacoes/{id}/encerrar` |
| Vagas e Matching | `/vagas` | CRUD completo, `PATCH /vagas/{id}/fechar` e `GET /vagas/{id}/matching` (score 0–100 por senioridade, trilha e linguagens) |
| Candidaturas | `/candidaturas` | Registro de candidatura (coloca vaga em `EM_ANDAMENTO`), listagem paginada e `PATCH /candidaturas/{id}/etapa` sincronizando o status do candidato |
| Dashboard / KPIs | `/dashboard/resumo` | Taxa de ocupação, *bench*, vagas abertas, alocações ativas/planejadas, distribuições e alocações próximas do vencimento |

### Catálogos auxiliares

| Catálogo | Rota | Operações disponíveis |
| --- | --- | --- |
| Cargos | `/cargos` | Cadastro (`Location`), consulta por ID, listagem paginada com filtro por nome (`PagedModel`), atualização e exclusão lógica |
| Cursos | `/cursos` | Cadastro (`Location`), consulta por ID, listagem paginada com filtro por nome (`PagedModel`), atualização e exclusão lógica |
| Instituições de ensino | `/instituicoes` | Cadastro (`Location`), consulta por ID, listagem paginada com filtro por nome (`PagedModel`), atualização, exclusão lógica e importação CSV síncrona (`/instituicoes/importacoes`) ou assíncrona (`/instituicoes/importacoes/assincrona` → `202 Accepted`) |
| Linguagens de programação | `/linguagens` | Cadastro (`Location`), consulta por ID, listagem paginada com filtro por nome (`PagedModel`), atualização e exclusão lógica |
| Trilhas de desenvolvimento | `/trilhas` | Cadastro (`Location`), consulta por ID, listagem paginada com filtro por nome (`PagedModel`), atualização e exclusão lógica |

Os erros HTTP seguem o padrão RFC 9457 (`ProblemDetail` / `application/problem+json`). O Liquibase aplica as migrações `001`–`019`, índices únicos parciais *case-insensitive* para soft delete e as cargas iniciais de trilhas e linguagens.

## Desenvolvimento local

O back-end usa Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA, PostgreSQL 18 e Liquibase.

1. Na pasta `backend`, copie `.env.example` para `.env` e preencha banco, usuário, senha, `JWT_SECRET` (mínimo 32 caracteres) e, opcionalmente, `ADMIN_BOOTSTRAP_EMAIL` / `ADMIN_BOOTSTRAP_PASSWORD` para criar o primeiro administrador.

   ```bash
   cd backend
   cp .env.example .env
   ```

2. **Subida completa com Docker Compose (API + PostgreSQL):**

   ```bash
   docker compose up -d --build
   ```

   Ou apenas o banco local (exposto em `127.0.0.1:5432`) para rodar a API via Maven:

   ```bash
   docker compose up -d postgres
   bash ./mvnw spring-boot:run
   ```

3. Obtenha um token JWT em `POST /auth/login` e envie `Authorization: Bearer <token>` nas rotas protegidas.

## Documentação e observabilidade

- **Swagger UI (suporta Bearer JWT; desativado por padrão em `prod`):** `http://localhost:8080/swagger-ui.html`
- **Especificação OpenAPI (JSON):** `http://localhost:8080/v3/api-docs`
- **Health check e probes:** `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness`
- **Informações da aplicação:** `/actuator/info`
- **Métricas (restrito a `ADMIN`):** `/actuator/metrics`
- **Rastreamento distribuído:** cabeçalho `X-Correlation-Id` propagado/gerado em todas as requisições, inserido no MDC dos logs e nas respostas `ProblemDetail` (RFC 9457).
- **Logs estruturados (produção):** ative `SPRING_PROFILES_ACTIVE=prod` para emissão nativa de logs JSON no formato ECS (`logging.structured.format.console: ecs`).
- **Rate limiting resiliente:** armazenamento extensível (`RateLimitStore` / `InMemoryRateLimitStore` com limpeza automática de janelas expiradas), headers `X-RateLimit-Limit` / `X-RateLimit-Remaining` e confiança em `X-Forwarded-For` controlada por `RATE_LIMIT_TRUST_PROXY_HEADERS` (padrão `false`).

## CI/CD

- **CI (`.github/workflows/ci.yml`):** em `push` e `pull_request` para `main` e `develop`, executa os testes (`unit`, `@WebMvcTest` e `Testcontainers` com PostgreSQL 18) e valida o build da imagem Docker (`backend/Dockerfile`).
- **CD (`.github/workflows/cd.yml`):** em `push` para `main`, tags `v*` ou disparo manual, publica a imagem multi-stage (usuário não-root `alocahub`) no GitHub Container Registry (`ghcr.io/<owner>/<repo>`).

## Testes

```bash
cd backend
bash ./mvnw test
```

O teste `AlocaHubIntegrationTest` utiliza **Testcontainers** (`postgres:18-alpine`) automaticamente quando o Docker está disponível (e no CI em `.github/workflows/ci.yml`), validando as migrações `001`–`019`, autenticação JWT, refresh tokens, auditoria LGPD, soft delete, importação CSV (síncrona e assíncrona), vagas/matching/candidaturas, dashboard, `X-Correlation-Id`, Actuator e OpenAPI.

Mantido por **David Alex**.
