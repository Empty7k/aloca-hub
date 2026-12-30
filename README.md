# AlocaHub

[![Backend CI](https://github.com/Empty7k/aloca-hub/actions/workflows/ci.yml/badge.svg)](https://github.com/Empty7k/aloca-hub/actions/workflows/ci.yml)
[![DAST (OWASP ZAP)](https://github.com/Empty7k/aloca-hub/actions/workflows/dast.yml/badge.svg)](https://github.com/Empty7k/aloca-hub/actions/workflows/dast.yml)
[![Backend CD (GHCR)](https://github.com/Empty7k/aloca-hub/actions/workflows/cd.yml/badge.svg)](https://github.com/Empty7k/aloca-hub/actions/workflows/cd.yml)
[![CodeQL](https://github.com/Empty7k/aloca-hub/actions/workflows/codeql.yml/badge.svg)](https://github.com/Empty7k/aloca-hub/actions/workflows/codeql.yml)
![Java 21](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot 4.2](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?logo=springboot&logoColor=white)
![Spring AI 2.0](https://img.shields.io/badge/Spring%20AI-2.0-6DB33F?logo=spring&logoColor=white)
![React 19](https://img.shields.io/badge/React-19%20%2B%20TypeScript-61DAFB?logo=react&logoColor=black)
![PostgreSQL 18 + pgvector](https://img.shields.io/badge/PostgreSQL%2018-pgvector-4169E1?logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-ready-2496ED?logo=docker&logoColor=white)
![OpenAPI 3](https://img.shields.io/badge/OpenAPI-3-6BA539?logo=openapiinitiative&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

Plataforma corporativa full-stack para **gestão de talentos, recrutamento e alocação de profissionais de TI** — construída com **Java 21**, **Spring Boot 4.2.1**, **Spring AI 2.0.4**, **React 19 + TypeScript** e **PostgreSQL 18 (`pgvector`)**.

O **AlocaHub** centraliza todo o ciclo operacional de consultorias e empresas de tecnologia: cadastro de clientes e vagas, *matching* técnico objetivo, acompanhamento de candidaturas, controle matemático de capacidade (≤ 100%), Assistente Inteligente com RAG + *Tool Calling* seguro e trilha completa de auditoria LGPD.

---

## Por que utilizar o AlocaHub?

Equipes de consultoria e engenharia frequentemente perdem tempo e assumem riscos operando com planilhas e ferramentas desconectadas. Veja como o AlocaHub resolve os principais gargalos:

| Desafio comum | Como o AlocaHub resolve |
| --- | --- |
| **Superalocação invisível (> 100%)** em projetos paralelos | Algoritmo temporal (*sweep-line*) garante matematicamente que a soma de alocações `ATIVA` + `PLANEJADA` nunca ultrapasse **100%** em nenhuma janela de datas. |
| **Falta de visibilidade de *bench* e encerramentos** | Dashboard executivo consolida taxa de ocupação, profissionais disponíveis, parciais/totais, vagas ativas, alertas operacionais e contratos próximos do fim. |
| **Triagem lenta e subjetiva de vagas** | Motor de *matching* (score **0–100**) ranqueia colaboradores disponíveis e candidatos elegíveis cruzando senioridade, trilha e stack técnica. |
| **Risco de alucinação ou escrita acidental por IA** | Assistente IA usa RAG estrito (`allowEmptyContext(false)`) sobre `pgvector` HNSW, *tools* somente leitura protegidas por RBAC (`ToolContext`) e exige **confirmação humana explícita** antes de gravar qualquer alocação. |
| **Dados pessoais expostos e falta de rastreabilidade** | Controle de acesso RBAC em 4 perfis, minimização LGPD nos *embeddings* vetoriais, *refresh tokens* SHA-256 com detecção de reuso e auditoria imutável (`REQUIRES_NEW`) incluindo `ACESSO_NEGADO` e `REUSO_REFRESH_TOKEN`. |
| **Custo de entrada e dependência de nuvem** | Executa 100% *self-hosted* via Docker Compose com **Ollama** local (custo zero) ou com **OpenAI** configurável por variáveis de ambiente. |

---

## Funcionalidades Implementadas

### 1. Interface Web (React 19 + TypeScript + Tailwind CSS v4)

Interface *Modern Enterprise SaaS* responsiva, acessível (associação completa de `<label>`/`id`/`name`), com suporte a **modo Claro, Escuro e Sistema** sem *flash* de tema (script externo compatível com CSP estrita) e **busca global (`Ctrl+K`)**:

- **Dashboard Executivo (`/`):** KPIs de operação, visão de capacidade e ocupação por senioridade, pipeline de candidatos, alertas operacionais, alocações recentes e próximos encerramentos.
- **Profissionais (`/profissionais`):** filtros combináveis por nome, status, senioridade, cargo, trilha e linguagem, barra de ocupação e painel lateral (`SlideOver`) com histórico de alocações e atalho para simulação (oculto para `VISUALIZADOR`).
- **Clientes (`/clientes`):** gestão de empresas clientes com validação matemática de CNPJ.
- **Vagas & Matching (`/vagas`):** cadastro/fechamento de vagas e painel de *matching* técnico (score 0–100) com filtro de pontuação mínima e isolamento automático de candidatos para `VISUALIZADOR`.
- **Alocações (`/alocacoes`):** alternância entre **Tabela** e **Timeline**, criação com pré-simulação, ativação de planejadas, encerramento e exclusão lógica (ações restritas por RBAC).
- **Candidatos (`/candidatos`):** CRUD completo, busca com debounce, filtro de status, chips multisseleção de linguagens, validação segura (`http://`/`https://`) de LinkedIn, histórico de candidaturas e exclusão com confirmação.
- **Candidaturas (`/candidaturas`):** filtros combináveis (`vagaId`, `candidatoId`, `etapa`), registro de candidatura e atualização de etapa com sincronização automática do status do candidato.
- **Catálogos (`/catalogos`):** gestão de Cargos, Cursos, Instituições, Linguagens e Trilhas, incluindo **importação CSV síncrona e assíncrona (`202 Accepted`)** de instituições com relatório de erros linha a linha.
- **Assistente IA (`/assistente`):** chat fundamentado no `pgvector` com selo de evidências, fontes citadas, telemetria de latência/tokens, seletor de escopos, recusa segura fora do domínio e **Simulador Rápido** com modal obrigatório de confirmação manual.
- **Usuários (`/usuarios` — `ADMIN`):** CRUD de contas e perfis RBAC, selo `"Você"` e bloqueio de autoexclusão.
- **Auditoria LGPD (`/auditoria` — `ADMIN`):** trilha imutável somente leitura com filtros por recurso (`AUTH`, `SEGURANCA`, `AI_RAG`, `AI_TOOL`, `AI_VECTOR_STORE`, `AI_SIMULACAO`, domínio core), ação (15 tipos) e usuário.

### 2. API REST (Java 21 + Spring Boot 4.2.1)

- **14 módulos REST** organizados em camadas (`controller`, `usecase`, `service`, `repository`, `mapper`, `dto` imutáveis em `record`).
- **22 *changesets* Liquibase (`001`–`022`)** com PostgreSQL 18, extensão `pgvector`, índice vetorial **HNSW (`COSINE_DISTANCE`)**, `@SoftDelete` com timestamp e índices únicos parciais *case-insensitive*.
- **Erros padronizados (RFC 9457 / `ProblemDetail`)** com `X-Correlation-Id` sanitizado e zero vazamento de *stacktrace*.
- **Validação de domínio:** algoritmo *sweep-line* para capacidade ≤ 100%, validador real de **CNPJ**, URL estrita `http(s)://` em `linkedinUrl` e mitigação de **CSV Injection** na importação em lote.
- **Observabilidade pronta para produção:** logs JSON estruturados **ECS** (`SPRING_PROFILES_ACTIVE=prod`), MDC com `X-Correlation-Id`, *graceful shutdown*, probes `/actuator/health/liveness` e `/actuator/health/readiness` e métricas `/actuator/metrics` restritas a `ADMIN`.

### 3. Assistente Inteligente (Spring AI 2.0.4 + `pgvector`)

- **RAG modular** com limiar de similaridade configurável (`AI_RAG_SIMILARITY_THRESHOLD`), `allowEmptyContext(false)` para recusa segura e sanitização de caracteres de controle.
- **Reindexação automática (`AFTER_COMMIT`)** em `REQUIRES_NEW` ao alterar colaboradores, candidatos ou vagas, com minimização LGPD (sem CPF, e-mail, telefone ou observações sensíveis nos vetores).
- **4 `@Tool`s somente leitura** protegidas por RBAC via `ToolContext`:
  - `consultarDisponibilidadeColaborador`
  - `verificarConflitosAlocacao`
  - `avaliarAderenciaVaga`
  - `simularAlocacao` (exige confirmação manual para gravar via `POST /alocacoes`)
- **Proteção contra loop / explosão de custos:** limite de chamadas (`spring.ai.tools.limits.max-total-tool-calls=6` → HTTP `429`) e bucket dedicado de *rate limit* (`RATE_LIMIT_AI_RPM=20`).
- **Suíte determinística de avaliação (20 cenários):** `IN_DOMAIN_RAG` **8/8 (100%)**, `TOOL_CALLING` **4/4 (100%)**, `OUT_OF_DOMAIN` **5/5 (100%)**, `SECURITY_GUARDRAIL` **3/3 (100%)**.

### 4. Segurança e DevSecOps

- **Autenticação:** JWT HS256 (OAuth2 Resource Server), BCrypt e *refresh tokens* opacos armazenados apenas como hash **SHA-256** com rotação obrigatória e detecção de reuso (revoga todas as sessões do usuário).
- **Auditoria LGPD imutável (`REQUIRES_NEW`):** 15 ações auditadas, incluindo `LOGIN_SUCESSO`, `LOGIN_FALHA`, `TOKEN_REFRESH`, `LOGOUT`, `CONSULTAR_IA`, `REINDEXAR_IA`, `EXECUTAR_FERRAMENTA_IA`, **`ACESSO_NEGADO`** (`recurso=SEGURANCA`) e **`REUSO_REFRESH_TOKEN`** (`recurso=AUTH`).
- **Rate Limiting em 3 buckets:** `login` (`15 rpm`), `api` (`120 rpm`) e `ai` (`20 rpm`), com confiança explícita em `X-Forwarded-For` controlada por `RATE_LIMIT_TRUST_PROXY_HEADERS` (padrão `false`).
- **Headers HTTP defensivos sem duplicidade:** `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`, `Permissions-Policy`, `server_tokens off` no Nginx e **CSP estrita** (`script-src 'self'`).
- **Pipeline DevSecOps completo no GitHub Actions:**
  - **SAST:** CodeQL (`java-kotlin`)
  - **Secret Scanning:** Gitleaks (`fetch-depth: 0`, bloqueante)
  - **Supply Chain / Containers:** Trivy bloqueante (`CRITICAL`/`HIGH`, `exit-code: 1`) em backend **e** frontend + Dependabot semanal
  - **DAST:** OWASP ZAP **API Scan** (`/v3/api-docs`) + **Baseline Scan** no SPA Nginx contra stack efêmero (**0 alertas High**)
  - **Testes & Cobertura:** JUnit 5, `@WebMvcTest`, Testcontainers (`pgvector/pgvector:pg18`), **JaCoCo (≥ 60%)** e **Vitest**

---

## Fluxo de Negócio e Arquitetura

```mermaid
flowchart LR
    E["Cliente"] --> V["Vaga"]
    V --> M["Matching (Score 0-100)"]
    M --> C["Candidatura (Etapas)"]
    C -->|"Aprovado / Contratado"| COL["Colaborador"]
    COL --> A["Alocação (Capacidade <= 100%)"]
    A --> D["Dashboard KPIs & Bench"]
```

```mermaid
flowchart TD
    WEB["Web App (React 19 + Nginx não-root)"] -->|"/api/*"| F1["CorrelationIdFilter (X-Correlation-Id + MDC)"]
    F1 --> F2["RateLimitFilter (login / api / ai)"]
    F2 --> F3["Spring Security (JWT HS256 + RBAC)"]
    F3 --> CTRL["Controllers REST (14 módulos)"]
    CTRL --> SVC["Use Cases & Services"]
    SVC --> AI["Spring AI 2.0 (RAG + Tool Calling RBAC)"]
    SVC --> REPO["Spring Data JPA / Hibernate 7"]
    REPO --> DB["PostgreSQL 18 + pgvector + Liquibase (001-022)"]
    AI --> DB
    SVC -.->|"REQUIRES_NEW"| AUD["Auditoria LGPD (15 ações)"]
    SVC -.->|"AFTER_COMMIT"| ASYNC["Async CSV & Vector Sync"]
```

---

## Matriz RBAC

| Recurso / Operação | `ADMIN` | `GESTOR` | `RECRUTADOR` | `VISUALIZADOR` |
| --- | :---: | :---: | :---: | :---: |
| Dashboard, Clientes, Colaboradores, Alocações, Vagas (leitura) | ✅ | ✅ | ✅ | ✅ |
| Matching de Vaga (candidatos no retorno) | ✅ | ✅ | ✅ | Somente colaboradores |
| Candidatos e Candidaturas (leitura) | ✅ | ✅ | ✅ | ❌ |
| Empresas, Vagas, Candidatos, Candidaturas, Colaboradores, Alocações (criar/editar) | ✅ | ✅ | ✅ | ❌ |
| Empresas, Vagas, Candidatos, Candidaturas, Colaboradores, Alocações (excluir) | ✅ | ✅ | ❌ | ❌ |
| Catálogos e Importação CSV (criar/editar/excluir) | ✅ | ❌ | ✅ | ❌ |
| Assistente IA (`POST /api/ai/ask`) | ✅ | ✅ | ✅ | Somente escopo interno |
| Simular Alocação (`POST /api/ai/simular-alocacao`) | ✅ | ✅ | ✅ | ❌ |
| Reindexar Base Vetorial (`POST /api/ai/reindexar`) | ✅ | ✅ | ❌ | ❌ |
| Usuários (`/auth/usuarios/**`), Auditoria (`/auditoria/**`) e Métricas (`/actuator/metrics/**`) | ✅ | ❌ | ❌ | ❌ |

---

## Mapa da API

| Grupo | Rota Base | Principais Operações |
| --- | --- | --- |
| Autenticação | `/auth` | `POST /login`, `POST /refresh`, `POST /logout`, `GET /me`, `PATCH /me/senha` |
| Usuários (`ADMIN`) | `/auth/usuarios` | `POST`, `GET` (filtros `nome`, `perfil`, `ativo`), `GET /{id}`, `PUT /{id}`, `DELETE /{id}` |
| Auditoria (`ADMIN`) | `/auditoria` | `GET` paginado (`recurso`, `acao`, `usuarioId`) |
| Empresas | `/empresas` | CRUD com UUID, validação real de CNPJ e *soft delete* |
| Candidatos | `/candidatos` | CRUD com UUID, `linkedinUrl` validado (`http(s)://`) e linguagens |
| Colaboradores | `/colaboradores` | CRUD com UUID, filtros combinados, ocupação ativa e conversão de candidato |
| Alocações | `/alocacoes` | CRUD com *sweep-line* ≤ 100%, `PATCH /{id}/ativar`, `PATCH /{id}/encerrar` |
| Vagas & Matching | `/vagas` | CRUD, `PATCH /{id}/fechar`, `GET /{id}/matching?minScore=` |
| Candidaturas | `/candidaturas` | Registro, filtros combinados, `PATCH /{id}/etapa` e exclusão lógica |
| Dashboard | `/dashboard/resumo` | KPIs, senioridade, pipeline, alertas e vencimentos (`?diasAviso=30`) |
| Assistente IA | `/api/ai` | `POST /ask`, `POST /simular-alocacao`, `POST /reindexar` |
| Catálogos | `/cargos`, `/cursos`, `/instituicoes`, `/linguagens`, `/trilhas` | CRUD paginado + CSV síncrono/assíncrono em `/instituicoes/importacoes` |
| Observabilidade | `/actuator` | `/health`, `/health/liveness`, `/health/readiness`, `/info`, `/metrics` (`ADMIN`) |

---

## Como Rodar

### Pré-requisitos

- **Docker** e **Docker Compose** (recomendado para subir Web + API + PostgreSQL 18 prontos).
- Para desenvolvimento local fora do Docker: **Java 21** e **Node.js 22**.

### 1. Configurar variáveis de ambiente

```bash
cd backend
cp .env.example .env
```

Principais variáveis em `backend/.env`:

| Variável | Descrição | Padrão / Exemplo |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | Perfil Spring (`prod` ou `demo`) | `prod` |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Credenciais do PostgreSQL 18 (`pgvector`) | obrigatórias |
| `JWT_SECRET` | Segredo HMAC HS256 (mínimo **32 caracteres**) | obrigatório |
| `CORS_ALLOWED_ORIGINS` | Origens permitidas | `http://localhost:3000,http://localhost:5173` |
| `RATE_LIMIT_LOGIN_RPM` / `API_RPM` / `AI_RPM` | Limites por minuto por bucket | `15` / `120` / `20` |
| `RATE_LIMIT_TRUST_PROXY_HEADERS` | Ativar somente atrás de proxy confiável | `false` |
| `SWAGGER_UI_ENABLED` / `API_DOCS_ENABLED` | Expor OpenAPI/Swagger | `false` em `prod` (`true` em `demo`) |
| `AI_CHAT_PROVIDER` / `AI_EMBEDDING_PROVIDER` | Provedor LLM (`ollama` ou `openai`) | `ollama` |
| `OLLAMA_BASE_URL` / `OLLAMA_PULL_STRATEGY` | Endpoint e download de modelos | `http://ollama:11434` / `never` |
| `OPENAI_API_KEY` | Chave OpenAI (quando provider = `openai`) | `disabled` |

### 2A. Stack completo (modo produção)

```bash
cd backend
docker compose up -d --build
```

- **Web App:** `http://localhost:3000` (Nginx não-root + proxy `/api/`)
- **API:** `http://localhost:8080`
- **Readiness Probe:** `http://localhost:8080/actuator/health/readiness`

### 2B. Modo Demo (dados fictícios + IA local opcional com Ollama)

```bash
cd backend
# Sem Ollama (subida rápida com todos os módulos e Swagger habilitados)
SPRING_PROFILES_ACTIVE=demo OLLAMA_PULL_STRATEGY=never docker compose up -d --build

# Com Ollama local (RAG + Tool Calling completos, custo zero)
SPRING_PROFILES_ACTIVE=demo OLLAMA_PULL_STRATEGY=when_missing docker compose --profile ai-local up -d --build
```

Contas criadas automaticamente pelo `DemoDataSeeder` (senha padrão: `Demo@AlocaHub2026!`, sobrescrevível via `DEMO_DEFAULT_PASSWORD`):

| Perfil | E-mail | Senha |
| --- | --- | --- |
| `ADMIN` | `admin@demo.alocahub.local` | `Demo@AlocaHub2026!` |
| `GESTOR` | `gestor@demo.alocahub.local` | `Demo@AlocaHub2026!` |
| `RECRUTADOR` | `recrutador@demo.alocahub.local` | `Demo@AlocaHub2026!` |
| `VISUALIZADOR` | `viewer@demo.alocahub.local` | `Demo@AlocaHub2026!` |

- **Swagger UI (Bearer JWT):** `http://localhost:8080/swagger-ui.html`

> No PowerShell (Windows), defina `SPRING_PROFILES_ACTIVE=demo` no `backend/.env` antes de executar `docker compose up -d --build`.

### 2C. Desenvolvimento local (Backend Maven + Frontend Vite)

```bash
# 1. Subir apenas PostgreSQL 18 + pgvector
cd backend
docker compose up -d postgres

# 2. Executar API (Java 21)
bash ./mvnw spring-boot:run   # Windows: .\mvnw.cmd spring-boot:run

# 3. Em outro terminal, executar Frontend (http://localhost:5173)
cd frontend
npm ci
npm run dev
```

### 3. Coleção HTTP e exemplos `curl`

Importe [`docs/http/aloca-hub.http`](docs/http/aloca-hub.http) (VS Code REST Client / IntelliJ HTTP Client) com o ambiente [`docs/http/http-client.env.json`](docs/http/http-client.env.json), ou teste diretamente:

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"<SEU_EMAIL>","senha":"<SUA_SENHA>"}' | jq -r '.accessToken')

curl -s "http://localhost:8080/dashboard/resumo?diasAviso=30" \
  -H "Authorization: Bearer $TOKEN"
```

---

## Como Executar os Testes

```bash
# Backend (unitários, @WebMvcTest, suíte de avaliação IA e Testcontainers pgvector)
cd backend
bash ./mvnw test
bash ./mvnw -Pcoverage verify   # gera target/site/jacoco/index.html (mín. 60%)

# Frontend (typecheck, Vitest e build de produção)
cd frontend
npm ci && npm run typecheck && npm test && npm run build
```

---

## CI/CD e Segurança Contínua

| Workflow | Arquivo | Execução |
| --- | --- | --- |
| **Backend CI + Frontend + Secret Scan** | [`.github/workflows/ci.yml`](.github/workflows/ci.yml) | Maven + Testcontainers + JaCoCo, Trivy bloqueante (`backend` + `frontend`), `npm run typecheck/test/build` e **Gitleaks** (`fetch-depth: 0`) |
| **DAST (OWASP ZAP)** | [`.github/workflows/dast.yml`](.github/workflows/dast.yml) | Sobe stack efêmero e roda **ZAP API Scan** (`/v3/api-docs`) + **Baseline Scan** no SPA (falha em qualquer alerta `High`) |
| **Backend CD (GHCR)** | [`.github/workflows/cd.yml`](.github/workflows/cd.yml) | Publica imagem multi-stage em `ghcr.io/empty7k/aloca-hub` em `push` para `main` e tags `v*` |
| **SAST (CodeQL)** | [`.github/workflows/codeql.yml`](.github/workflows/codeql.yml) | Análise estática `java-kotlin` em PRs, `main` e agendamento semanal |
| **Dependabot** | [`.github/dependabot.yml`](.github/dependabot.yml) | Atualizações semanais de Maven, npm, Docker e GitHub Actions |

---

## Estrutura do Repositório

```text
aloca-hub/
├── .github/
│   ├── dependabot.yml          # Atualizações semanais de dependências
│   └── workflows/              # ci.yml, dast.yml, cd.yml, codeql.yml
├── .gitleaks.toml              # Regras e allowlist cirúrgica de secret scanning
├── backend/
│   ├── Dockerfile              # Build multi-stage (JDK 21 -> JRE 21 Alpine não-root)
│   ├── docker-compose.yaml     # PostgreSQL 18 (pgvector) + API + Web + Ollama opcional
│   ├── .env.example            # Template de variáveis de ambiente
│   └── src/
│       ├── main/java/io/github/empty7k/alocahub/
│       │   ├── ai/             # RAG, VectorStore sync, Tools RBAC e simulação
│       │   ├── config/         # SecurityConfig, OpenApiConfig, AsyncConfig, DemoDataSeeder
│       │   ├── controller/     # 14 controllers REST
│       │   ├── dto/            # Records imutáveis de request/response
│       │   ├── entity/         # Entidades JPA (@SoftDelete + auditoria)
│       │   ├── enums/          # Enums de domínio e ações de auditoria
│       │   ├── exception/      # GlobalExceptionHandler (RFC 9457)
│       │   ├── mapper/         # Conversores Entity <-> DTO
│       │   ├── repository/     # Spring Data JPA Repositories
│       │   ├── security/       # JWT, CorrelationId, RateLimit, AccessDeniedHandler
│       │   ├── service/        # Regras de negócio, sweep-line, matching e CSV async
│       │   ├── usecase/        # Contratos de casos de uso
│       │   └── util/           # Validação de CNPJ e parser CSV
│       ├── main/resources/
│       │   ├── application*.yaml
│       │   └── db/changelog/   # Migrações Liquibase 001–022
│       └── test/               # Unitários, @WebMvcTest, eval IA (20 cenários) e Testcontainers
├── frontend/
│   ├── Dockerfile              # Build Vite -> Nginx unprivileged não-root
│   ├── nginx.conf              # Proxy /api/ sem headers duplicados + CSP estrita
│   ├── public/theme-init.js    # Anti-FOUC compatível com CSP script-src 'self'
│   └── src/
│       ├── components/         # Layout, UI primitives, gráficos e cards de IA
│       ├── context/            # AuthContext e ThemeContext (Light/Dark/System)
│       ├── lib/                # Cliente HTTP (refresh single-flight), formatadores e preview
│       ├── pages/              # 12 páginas (Login + 11 módulos funcionais)
│       └── types/              # Contratos TypeScript alinhados à API
├── docs/http/                  # Coleção HTTP (VS Code REST Client / IntelliJ)
├── LICENSE
└── README.md
```

---

## Licença

Distribuído sob a [Licença MIT](LICENSE).

---

## Autor

Desenvolvido por **David Alex** — [github.com/Empty7k](https://github.com/Empty7k).
