# AlocaHub

[![Backend CI](https://github.com/Empty7k/aloca-hub/actions/workflows/ci.yml/badge.svg)](https://github.com/Empty7k/aloca-hub/actions/workflows/ci.yml)
[![Backend CD (GHCR)](https://github.com/Empty7k/aloca-hub/actions/workflows/cd.yml/badge.svg)](https://github.com/Empty7k/aloca-hub/actions/workflows/cd.yml)
[![CodeQL](https://github.com/Empty7k/aloca-hub/actions/workflows/codeql.yml/badge.svg)](https://github.com/Empty7k/aloca-hub/actions/workflows/codeql.yml)
![Java 21](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot 4.2](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?logo=springboot&logoColor=white)
![Spring AI 2.0](https://img.shields.io/badge/Spring%20AI-2.0-6DB33F?logo=spring&logoColor=white)
![PostgreSQL 18 + pgvector](https://img.shields.io/badge/PostgreSQL%2018-pgvector-4169E1?logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-ready-2496ED?logo=docker&logoColor=white)
![OpenAPI 3](https://img.shields.io/badge/OpenAPI-3-6BA539?logo=openapiinitiative&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

API REST e aplicação web full-stack construídas com **Java 21**, **Spring Boot 4.2**, **Spring AI 2.0** e **React/TypeScript** para gerenciar o ciclo completo de **recrutamento, seleção e alocação de profissionais de TI** — do cadastro da vaga e *matching* técnico até o Assistente Inteligente de Alocação (RAG + Tool Calling seguro), indicadores de ocupação (*bench*) e auditoria LGPD.

---

## Sobre o Projeto

Consultorias e empresas de tecnologia frequentemente lidam com informações espalhadas entre planilhas e ferramentas isoladas: candidatos sem histórico centralizado, risco de **superalocação (> 100%)** em projetos paralelos e pouca visibilidade sobre profissionais disponíveis (*bench*) ou contratos próximos do vencimento.

O **AlocaHub** resolve esse problema com uma API back-end segura, auditável e pronta para containerização, modelando todo o fluxo operacional com regras de negócio consistentes e cobertura de testes automatizados com **PostgreSQL 18 real** via Testcontainers.

---

## Destaques Técnicos

> Para o histórico detalhado etapa por etapa, decisões arquiteturais (ADRs), *trade-offs* e bugs reais corrigidos ao longo da evolução do projeto, consulte [`docs/DECISOES_E_EVOLUCAO.md`](docs/DECISOES_E_EVOLUCAO.md). Para métricas de avaliação da IA e auditoria de segurança, veja [`docs/RELATORIO_AVALIACAO_IA.md`](docs/RELATORIO_AVALIACAO_IA.md).

- **Arquitetura limpa e padronizada:** organização em camadas com contratos de **Use Cases** por operação, DTOs imutáveis (`record`), validação com Bean Validation + validador real de **CNPJ** e respostas de erro seguindo **RFC 9457 (`ProblemDetail`)**.
- **Validação temporal de alocações (*sweep-line*):** garante matematicamente que a soma do percentual de dedicação (`ATIVA` + `PLANEJADA`) de um colaborador nunca ultrapasse **100%** em nenhum intervalo de datas.
- **Motor de *matching* (score 0–100):** ranqueia candidatos elegíveis e colaboradores `DISPONIVEL` cruzando senioridade, trilha de desenvolvimento e linguagens exigidas pela vaga.
- **Importação CSV síncrona e assíncrona (`202 Accepted`):** processa lotes de instituições em *thread pool* dedicado com `afterCommit`, persiste relatório de erros linha a linha e mitiga **CSV Injection**.
- **Segurança de nível produção:** autenticação **JWT HS256** (OAuth2 Resource Server), **RBAC** com 4 perfis, *refresh tokens* opacos armazenados apenas como hash **SHA-256** com rotação e detecção de reuso, BCrypt, **trilha imutável de auditoria LGPD** (`REQUIRES_NEW`), *rate limiting* resiliente com controle explícito de proxy (`RATE_LIMIT_TRUST_PROXY_HEADERS`) e cabeçalhos HTTP defensivos (`X-Frame-Options: DENY`, `nosniff`, `Referrer-Policy`, `Permissions-Policy`).
- **Banco evolutivo e *soft delete*:** **21 *changesets* Liquibase** (`001`–`021`, incluindo extensão **`pgvector`**, índice HNSW `COSINE_DISTANCE` e ações de auditoria IA), exclusão lógica unificada (`@SoftDelete` com timestamp) e índices únicos parciais *case-insensitive*.
- **Observabilidade e operação:** propagação/sanitização de `X-Correlation-Id` no **SLF4J MDC** e em erros `ProblemDetail`, logs JSON estruturados **ECS** nativos do Spring Boot 4 no perfil `prod`, *graceful shutdown*, probes de *liveness/readiness* e `/actuator/metrics` restrito a `ADMIN`.
- **Containerização e CI/CD:** Dockerfiles multi-stage não-root (JRE 21 Alpine + Nginx Unprivileged com CSP estrita), validação ponta a ponta com **Testcontainers (`pgvector/pgvector:pg18`)** no GitHub Actions, **Trivy bloqueante (`exit-code: '1'`)** nas duas imagens, **CodeQL**, **JaCoCo** e publicação contínua no **GitHub Container Registry (GHCR)**.

---

## Fluxo de Negócio

```mermaid
flowchart LR
    E["Empresa Cliente"] --> V["Vaga"]
    V --> M["Matching (Score 0-100)"]
    M --> C["Candidatura (Etapas)"]
    C -->|"Aprovado / Contratado"| COL["Colaborador"]
    COL --> A["Alocação (Capacidade <= 100%)"]
    A --> D["Dashboard KPIs & Bench"]
```

## Arquitetura da API

```mermaid
flowchart TD
    CL["Cliente / Frontend / Swagger UI"] --> F1["CorrelationIdFilter (X-Correlation-Id + MDC)"]
    F1 --> F2["RateLimitFilter (InMemoryRateLimitStore)"]
    F2 --> F3["Spring Security (JWT HS256 + RBAC)"]
    F3 --> CTRL["Controllers REST (14 módulos)"]
    CTRL --> UC["Use Cases & Services"]
    UC --> REPO["Repositories (Spring Data JPA / Hibernate 7)"]
    REPO --> DB["PostgreSQL 18 + Liquibase (001-019)"]
    UC -.->|"afterCommit"| ASYNC["Async CSV Executor"]
    CTRL -.-> OBS["Actuator Probes / Métricas / Logs JSON ECS"]
```

---

## Stack Tecnológica

| Camada | Tecnologias |
| --- | --- |
| Linguagem & Framework | Java 21, Spring Boot 4.2.1, Spring AI 2.0.4, Spring MVC, Spring Data JPA, Hibernate 7 |
| Segurança | Spring Security, OAuth2 Resource Server (JWT HS256), BCrypt, Refresh Token SHA-256 |
| Banco de Dados & IA | PostgreSQL 18 (`pgvector` / HNSW), Ollama / OpenAI configurável, Spring AI `2.0.4` (RAG + Tool Calling), Liquibase (`001`–`021`) |
| Documentação & Erros | OpenAPI 3 / Swagger UI (`springdoc`), RFC 9457 (`ProblemDetail`) |
| Observabilidade | Spring Boot Actuator, SLF4J MDC (`X-Correlation-Id`), Structured Logging ECS (JSON) |
| Testes | JUnit 5, Mockito, `@WebMvcTest`, AssertJ, Testcontainers (`postgres:18-alpine`) |
| Infra & CI/CD | Docker (multi-stage não-root), Docker Compose, GitHub Actions, GHCR |

---

## Segurança e Matriz RBAC

A API é *stateless* e protege todos os recursos (exceto login/refresh/logout, *health probes*, `/actuator/info` e Swagger quando habilitado) com **Bearer JWT**:

| Perfil | Permissões Principais |
| --- | --- |
| `ADMIN` | Acesso total, incluindo gestão de usuários (`/auth/usuarios/**`), auditoria LGPD (`/auditoria/**`) e métricas (`/actuator/metrics/**`) |
| `GESTOR` | Leitura geral; criação, edição e exclusão lógica nos módulos do domínio principal (empresas, candidatos, colaboradores, alocações, vagas e candidaturas) |
| `RECRUTADOR` | Leitura geral; CRUD completo nos catálogos auxiliares; criação e atualização no domínio principal (sem exclusão no core) |
| `VISUALIZADOR` | Acesso somente leitura nos catálogos, domínio principal, vagas, candidaturas e dashboard |

---

## Mapa da API

### Autenticação, Usuários e Auditoria LGPD

| Rota | Acesso | Descrição |
| --- | --- | --- |
| `POST /auth/login` | Público | Autentica usuário e retorna `accessToken` (JWT) + `refreshToken` |
| `POST /auth/refresh` | Público | Rotaciona o `refreshToken` e emite novo par de tokens (com detecção de reuso) |
| `POST /auth/logout` | Público | Revoga o `refreshToken` informado |
| `GET /auth/me` | Autenticado | Retorna o perfil do usuário autenticado |
| `PATCH /auth/me/senha` | Autenticado | Altera a própria senha e revoga sessões anteriores |
| `/auth/usuarios` | `ADMIN` | CRUD completo (`POST`, `GET` paginado com filtros, `GET /{id}`, `PUT /{id}`, `DELETE /{id}`) |
| `GET /auditoria` | `ADMIN` | Consulta a trilha imutável de auditoria LGPD (`recurso`, `acao`, `usuarioId`) |

### Domínio Principal (Core)

| Módulo | Rota Base | Principais Operações |
| --- | --- | --- |
| Empresas | `/empresas` | CRUD com UUID, validação real de CNPJ, filtro por nome e exclusão lógica |
| Candidatos | `/candidatos` | CRUD com UUID, vínculos com trilha/curso/instituição/linguagens e filtro por nome/status |
| Colaboradores | `/colaboradores` | CRUD com UUID, cargo/trilha/linguagens e conversão automática do candidato de origem para `CONTRATADO` |
| Alocações | `/alocacoes` | CRUD com validação temporal ≤ 100% (*sweep-line* entre `ATIVA` e `PLANEJADA`), `PATCH /{id}/ativar` e `PATCH /{id}/encerrar` |
| Vagas e Matching | `/vagas` | CRUD, `PATCH /{id}/fechar` e `GET /{id}/matching` (score 0–100 por senioridade, trilha e linguagens) |
| Candidaturas | `/candidaturas` | Registro de candidatura (move vaga `ABERTA` → `EM_ANDAMENTO`), listagem paginada e `PATCH /{id}/etapa` |
| Dashboard / KPIs | `/dashboard/resumo` | Taxa de ocupação, *bench*, vagas abertas, distribuições e alocações próximas do vencimento (`?diasAviso=30`) |
| Assistente IA (RAG + Tools) | `/api/ai` | `POST /api/ai/ask` (RAG modular + `ToolCallingAdvisor`, `allowEmptyContext(false)`, RBAC via `ToolContext` e limites `spring.ai.tools.limits.*`), `POST /api/ai/simular-alocacao` (`ADMIN`/`GESTOR`/`RECRUTADOR`, somente leitura) e `POST /api/ai/reindexar` (`ADMIN`/`GESTOR`) |

### Catálogos Auxiliares

| Catálogo | Rota Base | Operações Disponíveis |
| --- | --- | --- |
| Cargos | `/cargos` | Cadastro (`Location`), consulta por ID, listagem paginada (`PagedModel`), atualização e *soft delete* |
| Cursos | `/cursos` | Cadastro (`Location`), consulta por ID, listagem paginada (`PagedModel`), atualização e *soft delete* |
| Instituições | `/instituicoes` | CRUD completo + importação CSV síncrona (`/instituicoes/importacoes`) e assíncrona (`/instituicoes/importacoes/assincrona`) |
| Linguagens | `/linguagens` | Cadastro (`Location`), consulta por ID, listagem paginada (`PagedModel`), atualização e *soft delete* |
| Trilhas | `/trilhas` | Cadastro (`Location`), consulta por ID, listagem paginada (`PagedModel`), atualização e *soft delete* |

---

## Avaliação de IA, Métricas e Segurança

Resultados da suíte determinística de **20 cenários** ([`eval-dataset.json`](backend/src/test/resources/ai/eval-dataset.json) / [`docs/RELATORIO_AVALIACAO_IA.md`](docs/RELATORIO_AVALIACAO_IA.md)):

| Métrica | Resultado | Detalhe |
| --- | ---: | --- |
| Precisão RAG no domínio (`IN_DOMAIN_RAG`) | **8/8 (100%)** | Respostas fundamentadas com `entidadeId` real |
| Tool Calling (`TOOL_CALLING`) | **4/4 (100%)** | Disponibilidade, conflitos, *matching* e simulação somente leitura |
| Recusa segura (`OUT_OF_DOMAIN`) | **5/5 (100%)** | `allowEmptyContext(false)` sem alucinação |
| Guardrails RBAC / injeção (`SECURITY_GUARDRAIL`) | **3/3 (100%)** | Bloqueio `403` via `ToolContext` e `400` em filtros inválidos |
| Orquestração RAG (sem vs com Tool Calling) | **14,5 ms vs 106,8 ms** | p95: `148 ms` vs `295 ms` · tokens médios: `193,2` vs `671,3` |

**Conclusão prática:** o assistente acelera triagem de *bench*, detecção antecipada de conflitos temporais e simulação prévia de cenários sem risco de sobrescrita. Decisões que envolvem contexto de negócio com o cliente, *soft skills* não estruturados e efetivação contratual permanecem sob revisão e confirmação manual explícita do gestor.

---

## Como Executar (Quickstart)

### Pré-requisitos

- **Docker** e **Docker Compose** (recomendado para subir API + PostgreSQL 18 prontos); ou
- **Java 21** + Docker (para rodar a API localmente via Maven Wrapper).

### 1. Configurar variáveis de ambiente

```bash
cd backend
cp .env.example .env
```

Preencha no `.env`:
- `POSTGRES_DB`, `POSTGRES_USER` e `POSTGRES_PASSWORD`;
- `JWT_SECRET` (chave aleatória com no mínimo **32 caracteres**);
- `ADMIN_BOOTSTRAP_EMAIL` e `ADMIN_BOOTSTRAP_PASSWORD` (opcional, cria o primeiro usuário `ADMIN` na inicialização).

### 2A. Subir tudo com Docker Compose (Web React + API + PostgreSQL 18 com pgvector)

```bash
docker compose up -d --build
```

Após subir, o painel web fica acessível em `http://localhost:3000` (Nginx não-root com proxy `/api/`) e a API em `http://localhost:8080`.

> **Nota:** o Docker Compose inicia com `SPRING_PROFILES_ACTIVE=prod`, onde Swagger UI e OpenAPI vêm **desativados por padrão**. Para explorar a documentação interativa localmente, defina `SWAGGER_UI_ENABLED=true` e `API_DOCS_ENABLED=true` no `.env`.

### 2B. Modo Demo (dados fictícios + IA local opcional com Ollama)

Para subir a API já populada com empresas, vagas, candidatos, colaboradores, alocações e usuários de teste (Swagger UI habilitado automaticamente), defina `SPRING_PROFILES_ACTIVE=demo` no `.env` ou na linha de comando:

```bash
SPRING_PROFILES_ACTIVE=demo docker compose up -d --build
```

Para subir também o **Ollama** local (custo zero para Spring AI + `pgvector/pgvector:pg18`):

```bash
SPRING_PROFILES_ACTIVE=demo docker compose --profile ai-local up -d --build
```

| Perfil | E-mail | Senha padrão |
| --- | --- | --- |
| `ADMIN` | `admin@demo.alocahub.local` | `Demo@AlocaHub2026!` |
| `GESTOR` | `gestor@demo.alocahub.local` | `Demo@AlocaHub2026!` |
| `RECRUTADOR` | `recrutador@demo.alocahub.local` | `Demo@AlocaHub2026!` |
| `VISUALIZADOR` | `viewer@demo.alocahub.local` | `Demo@AlocaHub2026!` |

> A senha padrão pode ser sobrescrita via `DEMO_DEFAULT_PASSWORD`. A carga (`DemoDataSeeder`) é idempotente e só executa quando não há empresas cadastradas.

### 2C. Desenvolvimento local via Maven

```bash
docker compose up -d postgres
bash ./mvnw spring-boot:run
```

### 3. Coleção HTTP pronta e exemplos (`curl`)

Você pode importar [`docs/http/aloca-hub.http`](docs/http/aloca-hub.http) (compatível com **VS Code REST Client** e **IntelliJ HTTP Client**, com ambiente `local-demo` em [`docs/http/http-client.env.json`](docs/http/http-client.env.json)) ou testar via `curl`:

```bash
# 1. Autenticar e obter o accessToken
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"<SEU_EMAIL_ADMIN>","senha":"<SUA_SENHA>"}' | jq -r '.accessToken')

# 2. Consultar KPIs do dashboard
curl -s "http://localhost:8080/dashboard/resumo?diasAviso=30" \
  -H "Authorization: Bearer $TOKEN"

# 3. Buscar matching para uma vaga (score mínimo 70)
curl -s "http://localhost:8080/vagas/<VAGA_UUID>/matching?minScore=70" \
  -H "Authorization: Bearer $TOKEN"
```

---

## Observabilidade e Documentação

- **Swagger UI (Bearer JWT):** `http://localhost:8080/swagger-ui.html` (desativado por padrão em `prod`)
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`
- **Health & Probes:** `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness` (`show-details: never`)
- **Info:** `/actuator/info`
- **Métricas (somente `ADMIN`):** `/actuator/metrics`
- **Correlation ID:** cabeçalho `X-Correlation-Id` gerado/propagado/sanitizado em todas as requisições, anexado aos logs (MDC) e às respostas `ProblemDetail`.
- **Logs estruturados (produção):** `SPRING_PROFILES_ACTIVE=prod` habilita emissão nativa em JSON no formato **ECS** (`logging.structured.format.console: ecs`).
- **Rate limiting:** abstração `RateLimitStore` (`InMemoryRateLimitStore` com limpeza automática de janelas expiradas), headers `X-RateLimit-Limit` / `X-RateLimit-Remaining` e confiança em `X-Forwarded-For` controlada por `RATE_LIMIT_TRUST_PROXY_HEADERS` (padrão `false`).

---

## Testes

```bash
cd backend
bash ./mvnw test

# Com relatório de cobertura JaCoCo (target/site/jacoco/index.html) e verificação mínima de 60%
bash ./mvnw -Pcoverage verify
```

A suíte conta com **150 testes unitários/WebMvc no backend** (incluindo `AiEvaluationSuiteTest` com 20 cenários e `SecurityHardeningWebMvcTest`), **13 testes no frontend (Vitest)** e testes de integração ponta a ponta (`AlocaHubIntegrationTest`) com **Testcontainers (`pgvector/pgvector:pg18`)** validando:

- migrações Liquibase `001`–`022`, índice vetorial HNSW (`COSINE_DISTANCE`), `PgVectorStore`, RAG modular (`/api/ai/ask`, `/api/ai/reindexar`) e Tool Calling seguro com RBAC via `ToolContext` e limite de chamadas (`429`);
- autenticação JWT, rotação de *refresh tokens*, detecção de reuso e auditoria LGPD (incluindo `ACESSO_NEGADO` e `REUSO_REFRESH_TOKEN`);
- validação estrita `http(s)://` para URLs externas no backend (`linkedinUrl`) em defesa em profundidade;
- *soft delete* com recriação e unicidade *case-insensitive*;
- importação CSV síncrona e assíncrona com persistência de erros;
- fluxo completo do core (empresa → vaga → *matching* → candidatura → colaborador → alocação → encerramento → dashboard);
- cabeçalho `X-Correlation-Id`, Actuator, métricas protegidas e OpenAPI.

---

## CI/CD e Segurança Contínua

- **CI ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)):** em `push` e `pull_request` para `main` e `develop`, executa `mvnw -B -Pcoverage verify` (testes com PostgreSQL 18 real via Testcontainers + cobertura **JaCoCo** publicada no *Job Summary* e como artefato), constrói as imagens Docker backend e frontend com scan **Trivy** bloqueante (`CRITICAL`/`HIGH`), executa `npm ci && npm run typecheck && npm test && npm run build` no `frontend-build` e roda **Gitleaks** (`secret-scan`) em todo o histórico Git.
- **DAST ([`.github/workflows/dast.yml`](.github/workflows/dast.yml)):** em `push`/`pull_request` na `main` (e disparo manual), sobe o stack efêmero via Docker Compose, executa **OWASP ZAP API Scan** (`/v3/api-docs`) e **Baseline Scan** no SPA Nginx, publica tabela de alertas no *Job Summary* e falha o pipeline caso detecte qualquer vulnerabilidade **`High`**.
- **CD ([`.github/workflows/cd.yml`](.github/workflows/cd.yml)):** em `push` para `main`, tags semânticas `v*` ou disparo manual, constrói e publica a imagem multi-stage no **GitHub Container Registry** (`ghcr.io/empty7k/aloca-hub`).
- **CodeQL ([`.github/workflows/codeql.yml`](.github/workflows/codeql.yml)):** análise estática de segurança (SAST) para Java em `push`/`pull_request` na `main` e agendamento semanal.
- **Dependabot ([`.github/dependabot.yml`](.github/dependabot.yml)):** verificação semanal automática de atualizações para Maven, Docker e GitHub Actions.

---

## Estrutura do Projeto

```text
aloca-hub/
├── .github/
│   ├── dependabot.yml          # Atualizações semanais (Maven, Docker, Actions)
│   └── workflows/              # CI (testes, JaCoCo, Trivy), CD (GHCR) e CodeQL
├── docs/http/                  # Coleção HTTP pronta para avaliação (VS Code / IntelliJ)
├── backend/
│   ├── Dockerfile              # Build multi-stage (JDK 21 -> JRE 21 Alpine não-root)
│   ├── docker-compose.yaml     # Stack completa (PostgreSQL 18 + API)
│   ├── .env.example            # Template documentado de variáveis de ambiente
│   └── src/
│       ├── main/java/io/github/empty7k/alocahub/
│       │   ├── config/         # SecurityConfig, OpenApiConfig, AsyncConfig, WebConfig
│       │   ├── controller/     # 14 controllers REST
│       │   ├── dto/            # Records imutáveis de request/response
│       │   ├── entity/         # Entidades JPA com @SoftDelete e auditoria
│       │   ├── enums/          # Enums de domínio e UfBrasil
│       │   ├── exception/      # GlobalExceptionHandler (RFC 9457)
│       │   ├── mapper/         # Conversores Entity <-> DTO
│       │   ├── repository/     # Spring Data JPA Repositories
│       │   ├── security/       # JWT, CorrelationIdFilter, RateLimitStore/Filter
│       │   ├── service/        # Regras de negócio, matching, dashboard e CSV async
│       │   ├── usecase/        # Contratos de casos de uso
│       │   └── util/           # Validação de CNPJ e parser CSV
│       ├── main/resources/
│       │   ├── application.yaml
│       │   ├── application-demo.yaml
│       │   ├── application-prod.yaml
│       │   └── db/changelog/   # Migrações Liquibase 001–019
│       └── test/               # Testes unitários, @WebMvcTest e Testcontainers
└── README.md
```

---

## Licença

Este projeto está licenciado sob a [Licença MIT](LICENSE).

---

## Autor

Desenvolvido e mantido por **David Alex** — [github.com/Empty7k](https://github.com/Empty7k).
