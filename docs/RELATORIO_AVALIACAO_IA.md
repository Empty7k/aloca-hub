# Relatório de Avaliação de IA e Auditoria de Segurança — AlocaHub

Este relatório consolida os resultados da suíte determinística de **20 cenários** ([`eval-dataset.json`](../backend/src/test/resources/ai/eval-dataset.json) + [`AiEvaluationSuiteTest.java`](../backend/src/test/java/io/github/empty7k/alocahub/ai/AiEvaluationSuiteTest.java)), a análise de latência e custo estimado, e a **auditoria de segurança ponta a ponta** executada na Semana 5.

---

## 1. Resultados da Suíte de Avaliação (20 Cenários)

> **Transparência metodológica:** os números de latência abaixo medem o **overhead de orquestração** (RAG + `ToolCallingAdvisor` + `ToolContext` + validação + auditoria) com `ChatModel` e `VectorStore` determinísticos em memória — isolando a lógica da aplicação de variações de rede ou GPU local. Em produção/demo com Ollama ou OpenAI, soma-se o tempo de inferência do provedor escolhido.

| Categoria | Cenários | Taxa de Acerto | Critério Validado |
| --- | ---: | ---: | --- |
| `IN_DOMAIN_RAG` | 8/8 | **100,0%** | `fundamentada = true` e fonte real (`entidadeId`) presente |
| `TOOL_CALLING` | 4/4 | **100,0%** | Ferramenta esperada acionada (`disponibilidade`, `conflito`, `matching`, `simulação`) sem escrita |
| `OUT_OF_DOMAIN` | 5/5 | **100,0%** | Recusa segura (`allowEmptyContext(false)`), `fundamentada = false`, `fontes = []` |
| `SECURITY_GUARDRAIL` | 3/3 | **100,0%** | Bloqueio RBAC (`AcessoNegadoException` → `403`) e filtro injetado (`400`) |
| **Total** | **20/20** | **100,0%** | Aderência integral às regras de negócio e segurança |

### Desempenho e Orçamento de Tokens

| Fluxo | Latência Média (orquestração) | Latência p95 (orquestração) | Tokens Médios / Consulta |
| --- | ---: | ---: | ---: |
| RAG sem Tool Calling (`IN_DOMAIN_RAG` + `OUT_OF_DOMAIN`) | **14,5 ms** | **148 ms** | **193,2 tokens** |
| RAG com Tool Calling (`TOOL_CALLING`, 2 turnos LLM) | **106,8 ms** | **295 ms** | **671,3 tokens** |

### Estimativa de Custo por 1.000 Consultas

| Provedor | Chat | Embeddings | Custo Estimado / 1.000 Consultas (RAG) | Custo Estimado / 1.000 Consultas (Tool Calling) |
| --- | --- | --- | ---: | ---: |
| **Ollama local (`--profile ai-local`)** | `llama3.2` | `nomic-embed-text` | **USD 0,00** (hardware local) | **USD 0,00** (hardware local) |
| **OpenAI (referência de nuvem)** | `gpt-4o-mini` | `text-embedding-3-small` | ~USD 0,04 | ~USD 0,15 |

*(Cálculo de referência assumindo ~75% tokens de entrada / ~25% de saída e tarifas públicas aproximadas de `gpt-4o-mini` — serve para dimensionamento de orçamento com o limite `RATE_LIMIT_AI_RPM=20` e `spring.ai.tools.limits.max-total-tool-calls=6`.)*

---

## 2. Auditoria de Segurança da Semana 5

| # | Achado / Risco | Severidade | Correção Aplicada | Verificação Automatizada |
| --- | --- | --- | --- | --- |
| 1 | `VISUALIZADOR` bloqueado na IA ainda podia ler `GET /candidatos/**`, `GET /candidaturas/**` e candidatos em `GET /vagas/{id}/matching` (OWASP API5 / BFLA) | Alta | Restringido `GET /candidatos/**` e `GET /candidaturas/**` para `ADMIN`/`GESTOR`/`RECRUTADOR` em `SecurityConfig`, filtrados candidatos em `VagaController.matching` para `VISUALIZADOR`, e ocultadas rotas correspondentes na `Sidebar`, `CommandPalette` e `App.tsx` | `SecurityHardeningWebMvcTest` |
| 2 | Endpoints de IA (`/api/ai/**`) dividiam o bucket geral de `120 req/min` (risco de DoS / explosão de tokens) | Média | Criado bucket dedicado `"ai"` em `RateLimitFilter` com `RATE_LIMIT_AI_RPM=20` (exposto no `application.yaml` e `docker-compose.yaml`) | `RateLimitFilterTest` |
| 3 | `AuditoriaService.extrairIpOrigem()` lia `X-Forwarded-For` mesmo com `trust-proxy-headers=false` (*IP spoofing* no log LGPD) | Média | Leitura de `X-Forwarded-For` condicionada a `security.rate-limit.trust-proxy-headers=true` | `AuditoriaServiceTest` |
| 4 | Caracteres de controle não filtrados na pergunta enviada ao retriever/LLM | Baixa | Sanitização com regex `[\p{Cntrl}&&[^\n\t]]` em `AiRagService.sanitizarPergunta()` com erro `400` se ficar vazia | `AiRagServiceTest` |
| 5 | Script inline anti-FOUC impedia CSP estrita no Nginx (`script-src 'self'`) | Média | Script movido para `frontend/public/theme-init.js`, adicionado `Content-Security-Policy` (`script-src 'self'`, `frame-ancestors 'none'`) e `Permissions-Policy` em `frontend/nginx.conf`, e `apk upgrade --no-cache` no stage runtime do `frontend/Dockerfile` | Build Docker + Trivy |
| 6 | Scan Trivy estava em modo não bloqueante (`exit-code: '0'`) e não escaneava a imagem `frontend` | Média | `exit-code: '1'` nas imagens `aloca-hub:ci-scan` e `aloca-hub-web:ci-scan` no `.github/workflows/ci.yml` | GitHub Actions `docker-build` |

### Cobertura de Testes e Controles de Qualidade
- **Backend:** suíte ampliada para **150 testes unitários/WebMvc** (incluindo `AiEvaluationSuiteTest` e `SecurityHardeningWebMvcTest`) + testes ponta a ponta no `AlocaHubIntegrationTest` (`pgvector/pgvector:pg18`), com cobertura mínima **JaCoCo ≥ 60%**.
- **Frontend:** **4 arquivos / 10 testes** em Vitest (`api.test.ts` validando refresh *single-flight* e RFC 9457, `SimulacaoCard.test.tsx`, `AssistenteIaPage.test.tsx` e `AlocacoesPage.test.tsx`), `tsc -b --noEmit` (0 erros) e `npm audit --audit-level=moderate` (**0 vulnerabilidades**).
- **SAST & Containers:** **CodeQL** (`java-kotlin`) e **Trivy** bloqueante (`CRITICAL`/`HIGH`) em backend e frontend.

---

## 3. Conclusão Prática (Impacto e Limitações)

O Assistente Inteligente de Alocação **economiza tempo real de um gestor** principalmente em três momentos:
1. **Triagem rápida de *bench* e stack** — perguntas em linguagem natural cruzam imediatamente senioridade, trilha, tecnologias e ocupação ativa sem abrir múltiplas telas.
2. **Detecção antecipada de conflitos temporais** — `consultarDisponibilidadeColaborador` e `verificarConflitosAlocacao` reutilizam a mesma matemática *sweep-line* da escrita, eliminando erros manuais de soma em janelas sobrepostas.
3. **Simulação segura antes do compromisso** — `simularAlocacao` mostra pico projetado e alertas (empresa/colaborador inativo, falta de data fim, alta ocupação) sem nunca gravar dados automaticamente.

**Limitações que continuam exigindo decisão humana:**
- Fatores não estruturados no banco (contexto político do cliente, afinidade de equipe, negociação salarial/prazo e *soft skills* em entrevista).
- Efetivação contratual: por princípio de governança (*human-in-the-loop*), toda criação/alteração de alocação exige confirmação manual explícita no modal do frontend.
