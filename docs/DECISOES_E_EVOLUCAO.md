# Decisões Arquiteturais e Evolução Etapa por Etapa — AlocaHub

Este documento registra a linha do tempo técnica do **AlocaHub**: **o que** foi construído em cada etapa, **como** foi implementado, **quais decisões arquiteturais (ADRs)** foram tomadas e **o porquê** de cada escolha (incluindo *trade-offs*, bugs reais descobertos em execução e riscos mitigados).

---

## Visão Geral da Linha do Tempo

```mermaid
flowchart LR
    E18["Etapas 1–8<br/>Backend Core & Prod"] --> E9["Etapa 9<br/>Qualidade & Demo"]
    E9 --> E10A["Etapa 10A<br/>Frontend SaaS & Dark Mode"]
    E10A --> SB["Spring Boot 4.2.1<br/>& Semana 1 (pgvector)"]
    SB --> S2["Semana 2<br/>Ingestão & RAG Modular"]
    S2 --> S3["Semana 3<br/>Tool Calling & RBAC"]
    S3 --> S4["Semana 4<br/>Frontend IA & Compose"]
```

---

## 1. Etapas 1–8 — Fundação Backend, Segurança, Core e Prontidão de Produção

### Objetivo
Construir uma API REST corporativa em **Java 21** e **Spring Boot 4** cobrindo o ciclo completo de recrutamento, seleção e alocação de profissionais de TI, com segurança robusta, integridade temporal de dados, observabilidade e esteira CI/CD.

### O que foi implementado
- **Catálogos auxiliares e CSV:** `cargos`, `cursos`, `instituicoes`, `linguagens` e `trilhas`, com importação CSV síncrona e assíncrona (`202 Accepted`) em *thread pool* dedicado, relatório de erros por linha e proteção contra *CSV Injection*.
- **Módulos core:** `empresas` (com validador real de CNPJ), `candidatos`, `colaboradores`, `alocacoes`, `vagas`, *matching* técnico (`GET /vagas/{id}/matching`), `candidaturas` (sincronizadas com status do candidato) e `dashboard/resumo`.
- **Segurança & LGPD:** autenticação **JWT HS256** (OAuth2 Resource Server), **RBAC** (`ADMIN`, `GESTOR`, `RECRUTADOR`, `VISUALIZADOR`), *refresh tokens* opacos com hash SHA-256 + rotação + detecção de reuso, BCrypt, cabeçalhos defensivos (`X-Frame-Options: DENY`, `nosniff`, `Referrer-Policy`, `Permissions-Policy`), `RateLimitStore`/`InMemoryRateLimitStore` e trilha imutável `auditoria_evento`.
- **Observabilidade e entrega:** `CorrelationIdFilter` (SLF4J MDC + RFC 9457 `ProblemDetail`), logs JSON estruturados **ECS** no perfil `prod`, *graceful shutdown*, probes Actuator (`liveness`/`readiness`), `/actuator/metrics` restrito a `ADMIN`, Docker multi-stage não-root e pipelines GitHub Actions (`ci.yml` + `cd.yml` publicando no GHCR).

### Decisões e Porquê (ADRs)
- **Liquibase (`001`–`019`) + `hibernate.ddl-auto: validate`:**
  - *Por quê:* impede divergência silenciosa entre entidades JPA e o esquema do PostgreSQL em produção; cada mudança de banco é versionada, revisável e reproduzível nos testes com Testcontainers.
- **`@SoftDelete` unificado + índices únicos parciais *case-insensitive*:**
  - *Por quê:* preserva histórico referencial e auditoria LGPD ao excluir registros, ao mesmo tempo que permite recriar um registro com o mesmo nome/e-mail após exclusão lógica sem conflito de unicidade.
- **Algoritmo *sweep-line* em `AlocacaoService`:**
  - *Por quê:* validar sobreposições apenas comparando pares de datas falha quando há 3+ alocações parciais no mesmo período. Com eventos `+delta` em `dataInicio` e `-delta` em `dataFimPrevista + 1` (processando saídas antes de entradas em empate de data), a soma máxima nunca excede **100%** em nenhum dia, em complexidade $O(n \log n)$.
- **Auditoria em `@Transactional(propagation = Propagation.REQUIRES_NEW)`:**
  - *Por quê:* garante que eventos de auditoria sejam persistidos mesmo se a transação principal sofrer *rollback* ou quando o método chamador for `@Transactional(readOnly = true)`.
- **Refresh tokens armazenados apenas como hash SHA-256:**
  - *Por quê:* em caso de vazamento de banco, tokens opacos reais não podem ser reutilizados; a detecção de reuso revoga a família de sessões comprometida.
- **`RATE_LIMIT_TRUST_PROXY_HEADERS=false` por padrão:**
  - *Por quê:* confiar cegamente em `X-Forwarded-For` permite *spoofing* de IP para burlar o *rate limit* quando a API não está atrás de um proxy reverso controlado.
- **Motor de *matching* determinístico (30 senioridade / 25 trilha / 45 stack):**
  - *Por quê:* entrega ranking explicável, reproduzível e auditável sem depender de LLM, servindo também como base para a ferramenta `@Tool` na Semana 3.

---

## 2. Etapa 9 — Governança, Segurança Automatizada e Experiência de Portfólio

### Objetivo
Tornar o repositório auditável, seguro contra regressões e fácil de avaliar por recrutadores e revisores técnicos.

### O que foi implementado
- **JaCoCo `0.8.13` (perfil opt-in `-Pcoverage`):** piso mínimo de **60% de cobertura de linhas** e publicação de resumo no *Job Summary* do GitHub Actions.
- **Segurança contínua:** **Trivy** (`aquasecurity/trivy-action@v0.36.0`) no job `docker-build`, **CodeQL** (`v4`) em `.github/workflows/codeql.yml` e **Dependabot** semanal (Maven, Docker, GitHub Actions).
- **Perfil `demo` e coleção HTTP:** `application-demo.yaml`, `DemoDataSeeder` idempotente e `docs/http/aloca-hub.http` + `http-client.env.json`.

### Decisões e Porquê
- **Perfil `-Pcoverage` opt-in:** mantém execuções rápidas no desenvolvimento local enquanto obriga cobertura e relatório no CI.
- **Fixação de `trivy-action@v0.36.0` e `codeql-action@v4`:** corrigiu falha de tag inexistente (`0.28.0` sem prefixo `v`) e garantiu compatibilidade com runners modernos do GitHub Actions.
- **Remoção de arquivos locais de agente (`.agents/`) do Git:** evita vazar configuração local em repositório público de portfólio.

---

## 3. Etapa 10A — Fundação Frontend Modern Enterprise SaaS + Modo Noturno

### Objetivo
Construir a base web em **React 19 + TypeScript + Vite 6 + Tailwind v4** com estética corporativa sóbria (sem visual genérico de IA) e suporte nativo a modo claro, escuro e sistema.

### O que foi implementado
- **Design System semântico:** tokens CSS em `frontend/src/index.css` (paleta `#F7F8FA`, `#FFFFFF`, `#17202D`, `#344B67`, `#547B72`), tipografia Inter, ícones Lucide (`strokeWidth={1.75}`), raios de borda `6px`–`10px`, sem gradientes roxos/azuis ou *glassmorphism*.
- **Tema sem FOUC:** `ThemeContext.tsx` gerencia `light`, `dark` e `system` com variáveis CSS semânticas.
- **Shell de navegação:** `LoginPage`, `Sidebar` recolhível, `Topbar`, `CommandPalette` (`Ctrl+K`), `DashboardPage`, `ToastProvider` e componentes base (`Avatar`, `Badge`, `Button`, `CapacityBar`, `Card`, `EmptyState`, `Skeleton`).
- **Comunicação resiliente com a API:** `frontend/src/lib/api.ts` com propagação de `X-Correlation-Id`, erro tipado `ApiError` (RFC 9457) e renovação silenciosa *single-flight* de JWT.
- **Enriquecimento aditivo no backend:** `DashboardResumoResponseDTO` ganhou `colaboradoresParcialmenteAlocados` / `colaboradoresTotalmenteAlocados` e `ColaboradorResponseDTO` ganhou `ocupacaoAtualPercentual` com filtros combináveis via `Specification`, sem quebrar nenhum contrato existente.

### Decisões e Porquê
- **Estética Linear/Ramp/Deel/Ashby:** prioriza confiança corporativa, leitura rápida em tabelas densas e hierarquia tipográfica clara.
- **Renovação JWT *single-flight* (`inFlightRefresh`):** evita corrida de múltiplos `POST /auth/refresh` simultâneos quando várias queries recebem `401` ao mesmo tempo — crítico porque o backend rotaciona e detecta reuso de *refresh tokens*!
- **Enriquecimento aditivo:** permite evoluir o dashboard sem criar *breaking changes* para clientes existentes.

---

## 4. Upgrade Spring Boot `4.2.1` + Semana 1 — Fundação Spring AI e `pgvector`

### Objetivo
Eliminar vulnerabilidades de imagem/dependências e preparar o banco vetorial e a configuração multi-provedor do Spring AI.

### O que foi implementado
- **Upgrade:** `spring-boot-starter-parent` `4.1.2` → **`4.2.1`** (`tomcat-embed-core:11.0.30`) e `apk upgrade --no-cache` no `backend/Dockerfile`.
- **Spring AI `2.0.4`:** importação de `spring-ai-bom:2.0.4` e starters `ollama`, `openai` e `vector-store-pgvector`.
- **PostgreSQL + `pgvector`:** troca para `pgvector/pgvector:pg18` no `docker-compose.yaml` e no `AlocaHubIntegrationTest`, mais serviço opcional `ollama` (`--profile ai-local`).
- **Liquibase `020-habilitar-pgvector-e-vector-store.sql`:** habilita extensões `vector`, `hstore` e `uuid-ossp`, cria `vector_store` (768 dimensões) e índice **HNSW** com `vector_cosine_ops`.

### Decisões e Porquê
- **Resultado no Trivy:** atualização combinada do Spring Boot `4.2.1` + pacotes Alpine zerou vulnerabilidades **`HIGH`/`CRITICAL`**.
- **Ollama opcional (`ai-local`) + OpenAI configurável por env:** permite rodar localmente com custo zero (ex.: `llama3.2` + `nomic-embed-text`) sem acoplar o código ao provedor de produção.
- **Desativação explícita de modalidades OpenAI não utilizadas (`audio.speech`, `audio.transcription`, `image`, `moderation` = `none`):** o starter OpenAI do Spring AI `2.0.4` auto-configura essas modalidades por padrão e quebrava o boot quando `OPENAI_API_KEY` não estava definida.
- **`initialize-schema: false` no `PgVectorStore`:** mantém todo o ciclo de vida DDL sob controle exclusivo do Liquibase.

---

## 5. Semana 2 — Pipeline de Ingestão Vetorial e RAG Modular

### Objetivo
Transformar colaboradores, candidatos e vagas em documentos vetoriais pesquisáveis com minimização LGPD e expor `POST /api/ai/ask` fundamentado em fontes reais e com recusa segura fora do domínio.

### O que foi implementado
- **Liquibase `021-expandir-acoes-auditoria-ia.sql`:** adiciona `CONSULTAR_IA`, `REINDEXAR_IA` e `EXECUTAR_FERRAMENTA_IA` à restrição `ck_auditoria_acao`.
- **`AiIndexacaoService` + `AiIndexacaoEventListener`:**
  - IDs UUID determinísticos (`UUID.nameUUIDFromBytes(tipo + ":" + id)`) para reindexação/upsert idempotente.
  - Minimização LGPD: omite e-mail, telefone e URL do LinkedIn do texto indexado.
  - Metadado `visibilidade` (`INTERNO` para colaboradores/vagas, `RECRUTAMENTO` para candidatos).
  - Sincronização assíncrona lógica via `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` disparada por `ColaboradorService`, `CandidatoService` e `VagaService`.
- **`AiRagService`:** usa `RetrievalAugmentationAdvisor`, `VectorStoreDocumentRetriever` com filtro RBAC (`FilterExpressionBuilder`), `ContextualQueryAugmenter` com `allowEmptyContext(false)` e auditoria de latência e tokens.
- **Endpoints:** `POST /api/ai/ask` (autenticado) e `POST /api/ai/reindexar` (`ADMIN`/`GESTOR`), além de `ServicoIndisponivelException` → HTTP `503` (RFC 9457).

### Decisões, Armadilhas Reais e Porquê
- **Remover `readOnly = true` e usar `Propagation.REQUIRES_NEW` em `AiIndexacaoService`:**
  - *Bug real pego no CI (Testcontainers PostgreSQL):* `SQL state [25006]: cannot execute DELETE in a read-only transaction`. O `PgVectorStore.doDelete` executa `DELETE FROM public.vector_store`; além disso, listeners `AFTER_COMMIT` exigem `REQUIRES_NEW` para abrir uma transação nova read-write.
- **Injetar `ObjectProvider<ChatModel>` em vez de `@ConditionalOnBean(ChatModel.class)` em `AiConfig`:**
  - *Bug real pego no CI:* `@ConditionalOnBean` em classe `@Configuration` do usuário é avaliado antes do registro de auto-configurações/`@TestConfiguration`, fazendo `POST /api/ai/ask` retornar `503` indevidamente. Injetar `ObjectProvider<ChatModel>` resolve o bean sob demanda de forma determinística.
- **Pacote e template no Spring AI `2.0.4`:**
  - `ContextualQueryAugmenter` fica em `org.springframework.ai.rag.generation.augmentation`.
  - `EMPTY_CONTEXT_PROMPT` **não** pode conter `{query}` porque `augmentQueryWhenEmptyContext` renderiza o template sem variáveis (`IllegalStateException` se incluir `{query}`).
- **RBAC no `VectorStoreDocumentRetriever`, nunca no prompt:** garante matematicamente que um usuário `VISUALIZADOR` jamais recupere vetores de candidatos no contexto enviado ao LLM.

---

## 6. Semana 3 — Tool Calling Seguro, RBAC via `ToolContext` e Simulação Somente Leitura

### Objetivo
Permitir que o assistente execute verificações reais de disponibilidade, conflitos de agenda, aderência técnica e simulação de alocação sem risco de escrita acidental, vazamento entre perfis ou loops infinitos de custo.

### O que foi implementado
- **Configuração de limites:** `spring.ai.tools.limits.max-total-tool-calls` (`6` prod / `4` test), `max-calls-per-tool-default` (`3` prod / `2` test) e `on-limit-exceeded: THROW`.
- **`AlocacaoSimulacaoService` (`@Transactional(readOnly = true)`):** reutiliza a matemática *sweep-line* para `consultarDisponibilidade`, `verificarConflitos` e `simularAlocacao`, retornando sempre `requerConfirmacaoManual=true` e `efetivada=false`.
- **`AlocacaoAiTools` (`@Tool` + `@ToolParam`):**
  - `consultarDisponibilidadeColaborador` (leitura interna)
  - `verificarConflitosAlocacao` (leitura interna)
  - `avaliarAderenciaVaga` (omite candidatos para `VISUALIZADOR`)
  - `simularAlocacao` (exige `ADMIN`/`GESTOR`/`RECRUTADOR` via `ToolContext`; bloqueio *fail-closed* auditado com `EXECUTAR_FERRAMENTA_IA`)
- **Exceções & HTTP:**
  - `ToolExecutionExceptionProcessor` em `AiConfig` relançando `AcessoNegadoException` → HTTP **`403 Forbidden`**.
  - Handler de `ToolCallLimitExceededException` em `GlobalExceptionHandler` → HTTP **`429 Too Many Requests`**.
- **Enriquecimento RAG com IDs reais:** `AiIndexacaoService` passou a incluir `ID: <uuid>` (e `Empresa ID: <uuid>` nas vagas) no texto indexado, mantendo e-mail/telefone/LinkedIn excluídos (LGPD).
- **Novo endpoint REST:** `POST /api/ai/simular-alocacao` (`ADMIN`/`GESTOR`/`RECRUTADOR`), compartilhando `AlocacaoSimulacaoService` para uso direto pelo frontend.

### Decisões, Armadilhas Reais e Porquê
- **RBAC via `ToolContext` (*fail-closed*):** o papel do usuário vem exclusivamente do `SecurityContextHolder` (JWT validado) e trafega pelo `ToolContext` Java — nunca por instruções no prompt, eliminando risco de *prompt injection* elevar privilégios.
- **Relançar `AcessoNegadoException` no `ToolExecutionExceptionProcessor`:** por padrão, o Spring AI devolve exceções de ferramentas como texto ao LLM; relançar `AcessoNegadoException` garante resposta HTTP `403` imediata sem deixar o modelo tentar contornar ou mascarar a negação.
- **Ordem dos Advisors (`ragAdvisor` com `ToolCallingAdvisor.DEFAULT_ORDER - 100`):** sem essa ordenação explícita, a busca vetorial no `pgvector` seria reexecutada a cada volta do loop de *Tool Calling*.
- **Detecção de `finishReason = "toolCallLimitExceeded"` em `AiRagService`:**
  - *Descoberta real nos testes locais:* no Spring AI `2.0.4`, o `ToolCallingAdvisor.adviseCall` captura `ToolCallLimitExceededException` internamente e retorna um `ChatResponse` com `finishReason = "toolCallLimitExceeded"`. Inspecionar esse `finishReason` permite auditar o incidente e relançar `ToolCallLimitExceededException` para responder `429 Too Many Requests`.
- **Validação de entradas antes da consulta ao banco em `AlocacaoSimulacaoService`:** garante falha rápida (`400 Bad Request`) para datas/percentuais inválidos antes de consultar `ColaboradorRepository`.
- **Separação simulação vs escrita (*human-in-the-loop*):** nenhuma ferramenta `@Tool` tem acesso a `AlocacaoService.criar(...)`; toda efetivação continua passando por confirmação explícita do usuário em `POST /alocacoes`.

---

## 7. Semana 4 — Frontend React/TS Integrado, Assistente de Alocação e Docker Compose Full-Stack

### Objetivo
Entregar a experiência ponta a ponta no navegador mantendo o Design System **Modern Enterprise SaaS**, com painel do Assistente de Alocação, evidências/fontes recuperadas, confirmação manual obrigatória para efetivar alocações simuladas, módulos operacionais conectados à API real, execução completa via Docker Compose e testes automatizados no frontend.

### Decisões Arquiteturais
- **Preservar o shell e tokens da Etapa 10A:** evoluir sobre a estrutura já aprovada (`AppShell`, `Sidebar`, `Topbar`, `ThemeContext`, `AuthContext`, `apiRequest`) em vez de reescrever.
- **Confirmação manual obrigatória (*human-in-the-loop*):** tanto no chat quanto no simulador rápido, o `SimulacaoCard` exibe o aviso explícito `Simulação — não gravada` e abre um **modal de confirmação** detalhando os dados antes de disparar `POST /alocacoes`. Perfis `VISUALIZADOR` não veem o botão de efetivação.
- **Módulos operacionais integrados:** `/assistente`, `/profissionais` (filtros + drawer), `/alocacoes` (tabela + timeline + pré-simulação), `/clientes`, `/vagas` (com drawer de *matching* 0–100) e `/catalogos` (com upload CSV assíncrono).
- **Nginx unprivileged (`nginxinc/nginx-unprivileged:1.27-alpine`) + serviço `web` no Compose:**
  - `location /api/ { proxy_pass http://api:8080/; }` espelha exatamente o rewrite do `vite.config.ts` (com barra final, removendo apenas o primeiro `/api/` para que `/api/api/ai/ask` chegue como `/api/ai/ask` no Spring Boot).
  - Mantém imagem leve, não-root e pronta para validação no Docker Compose (`postgres` + `api` + `web`).
- **Vitest + React Testing Library em `vitest.config.ts` separado:** valida os fluxos críticos (confirmação manual no `SimulacaoCard` e envio/evidências/recusa no `AssistenteIaPage`) sem conflitar com os tipos do `vite.config.ts` no `tsc -b`.

---

## 8. Semana 5 — Avaliação de Qualidade (20 Cenários), Auditoria de Segurança e Fechamento

### Objetivo
Fechar o ciclo de 5 semanas com métricas reproduzíveis de confiabilidade/segurança da IA, endurecimento ponta a ponta (backend, frontend, Nginx e CI) e documentação executiva pronta para portfólio.

### O que foi implementado
- **Suíte de avaliação determinística de 20 cenários:** `backend/src/test/resources/ai/eval-dataset.json` + `AiEvaluationSuiteTest.java` (8 `IN_DOMAIN_RAG`, 4 `TOOL_CALLING`, 5 `OUT_OF_DOMAIN`, 3 `SECURITY_GUARDRAIL`) — resultado **20/20 (100%)**.
- **6 endurecimentos reais de segurança** (detalhados em [`docs/RELATORIO_AVALIACAO_IA.md`](RELATORIO_AVALIACAO_IA.md)):
  1. Paridade RBAC/LGPD em `GET /candidatos/**`, `GET /candidaturas/**`, `GET /vagas/{id}/matching` e rotas do frontend.
  2. Bucket dedicado `"ai"` no `RateLimitFilter` (`RATE_LIMIT_AI_RPM=20`).
  3. Proteção contra *IP spoofing* em `AuditoriaService.extrairIpOrigem()` respeitando `trust-proxy-headers`.
  4. Sanitização de caracteres de controle em `AiRagService.sanitizarPergunta()`.
  5. CSP estrita (`script-src 'self'`, sem script inline via `frontend/public/theme-init.js`), `Permissions-Policy` no Nginx e `apk upgrade --no-cache` no `frontend/Dockerfile`.
  6. Trivy bloqueante (`exit-code: '1'`) tanto na imagem backend quanto na imagem frontend no `.github/workflows/ci.yml`.
- **Testes adicionais:** `SecurityHardeningWebMvcTest`, bucket IA em `RateLimitFilterTest`, *trust-proxy* em `AuditoriaServiceTest`, sanitização em `AiRagServiceTest`, refresh *single-flight* / RFC 9457 em `api.test.ts`, erros `403`/`429`/`503` em `AssistenteIaPage.test.tsx` e RBAC em `AlocacoesPage.test.tsx`.
- **Documentação executiva:** [`docs/RELATORIO_AVALIACAO_IA.md`](RELATORIO_AVALIACAO_IA.md).

### Decisões e Porquê
- **Trivy bloqueante (`exit-code: '1'`) apenas após estabilizar `apk upgrade` e Spring Boot `4.2.1`:** transforma segurança de container em *quality gate* real no PR sem quebrar o desenvolvimento com CVEs já corrigidas.
- **Script anti-FOUC externo (`/theme-init.js`):** preserva zero *flash* de tema no carregamento e permite manter `script-src 'self'` sem `'unsafe-inline'` na CSP.
- **Dataset versionado no Git (`eval-dataset.json`):** garante avaliação reproduzível e comparável a cada evolução de prompt, limiar de similaridade ou modelo LLM.

---

## 9. Etapa 10C (Extra) — 100% das Telas do Frontend Implementadas

### O que foi implementado
Substituídos os 4 últimos placeholders em `frontend/src/App.tsx` (removendo `ModulePlaceholderPage.tsx`):
- **`/candidatos` (`CandidatosPage.tsx`):** CRUD completo (`POST`/`PUT`/`DELETE`), filtros por nome e status, seleção múltipla de linguagens, drawer com dados detalhados, validação de URL segura no link do LinkedIn e histórico de candidaturas.
- **`/candidaturas` (`CandidaturasPage.tsx`):** filtros combináveis (`vagaId`, `candidatoId`, `etapa`), criação de candidatura, atualização de etapa via modal (`PATCH /candidaturas/{id}/etapa` com sincronização automática do status do candidato) e exclusão lógica.
- **`/usuarios` (`UsuariosPage.tsx` — `ADMIN`):** CRUD de contas e perfis RBAC com proteção impedindo autoexclusão do próprio usuário autenticado.
- **`/auditoria` (`AuditoriaPage.tsx` — `ADMIN`):** trilha imutável LGPD somente leitura com filtros por recurso (incluindo `AI_RAG`, `AI_TOOL`, `AI_VECTOR_STORE`, `AI_SIMULACAO`), ação e usuário.
- **Testes adicionais (Vitest):** `CandidaturasPage.test.tsx`, `UsuariosPage.test.tsx` e `AuditoriaPage.test.tsx` (**7 arquivos / 13 testes**).

---

## 10. Hardening DevSecOps — Validação de URL, Auditoria de Segurança, Gitleaks e OWASP ZAP

### O que foi implementado
- **Validação estrita `http(s)://` em `linkedinUrl` (`CandidatoRequestDTO.java`):** `@Pattern(regexp = "^(\\s*|https?://\\S+)$")` rejeita esquemas perigosos (`javascript:`, `data:`, `vbscript:`) diretamente na API com HTTP `400 Bad Request` (defesa em profundidade além da sanitização no frontend).
- **Eventos dedicados de auditoria de segurança (Liquibase `022`):** adicionadas ações `ACESSO_NEGADO` e `REUSO_REFRESH_TOKEN` no banco (`ck_auditoria_acao`), no enum `AcaoAuditoria`, em `RestAccessDeniedHandler` (`recurso=SEGURANCA`), em `RefreshTokenService` (`recurso=AUTH`, persistido em `REQUIRES_NEW` antes do rollback da exceção) e nos filtros/badges da tela `AuditoriaPage.tsx`.
- **Secret Scanning (`.gitleaks.toml` + job `secret-scan` em `.github/workflows/ci.yml`):** varredura bloqueante com `ghcr.io/gitleaks/gitleaks:v8.24.2` no histórico completo (`fetch-depth: 0`), com allowlist cirúrgica apenas para templates `.env.example` e fixture local `docs/http/http-client.env.json`.
- **DAST Automatizado (`.github/workflows/dast.yml`):** sobe o stack efêmero (`postgres` + `api` + `web`), executa **OWASP ZAP API Scan** (`/v3/api-docs`) e **OWASP ZAP Baseline Scan** (`http://127.0.0.1:3000`), publica resumo no `$GITHUB_STEP_SUMMARY`, salva artefatos (`owasp-zap-reports`) e falha o pipeline em qualquer alerta **`High`**.

### Decisões e Porquê
- **Auditoria em `RestAccessDeniedHandler` e `RefreshTokenService` via `ObjectProvider<AuditoriaService>`:** mantém compatibilidade com testes unitários isolados sem depender de contexto completo e garante persistência em `REQUIRES_NEW` mesmo quando a transação de login/refresh sofre rollback.
- **ZAP rodando contra stack efêmero em CI em vez de ambiente produtivo:** permite execução reproduzível e agressiva de descoberta de falhas sem risco de poluir logs, disparar *rate-limit* ou degradar disponibilidade em produção.
- **Container oficial do Gitleaks em vez de Action com licença:** mantém o pipeline 100% open-source, reprodutível e sem dependência de chave comercial.
