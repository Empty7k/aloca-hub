# Roteiro de Demonstração (90s) — AlocaHub

Guia rápido para gravar um GIF ou vídeo curto de portfólio / LinkedIn destacando arquitetura full-stack, RAG + Tool Calling e guardrails de segurança.

## Preparação (2 min)

```bash
cd backend
SPRING_PROFILES_ACTIVE=demo docker compose --profile ai-local up -d --build
```

- Web App: `http://localhost:3000` (Nginx não-root + CSP estrita)
- API / Swagger (perfil `demo`): `http://localhost:8080/swagger-ui.html`
- Login `GESTOR`: `gestor@demo.alocahub.local` / `Demo@AlocaHub2026!`
- Login `VISUALIZADOR`: `viewer@demo.alocahub.local` / `Demo@AlocaHub2026!`

*(Dica: para gravar apenas a UI rapidamente sem Ollama, o modo preview em desenvolvimento também suporta todas as telas.)*

## Sequência Sugerida (90 segundos)

| Tempo | Tela / Ação | O que destacar na legenda/narração |
| --- | --- | --- |
| **0–15s** | Login + Dashboard (`/`) + alternância Claro/Escuro | Estética *Modern Enterprise SaaS*, KPIs de ocupação/bench, vencimentos próximos e dark mode sem FOUC. |
| **15–30s** | Profissionais (`/profissionais`) → abrir drawer | Filtros combináveis por trilha/tecnologia/senioridade e histórico de alocações. |
| **30–50s** | Assistente IA (`/assistente`) → perguntar *"Quem tem experiência em Java e está disponível?"* | RAG no `pgvector` (HNSW), badge **Fundamentada na base**, cards de evidências/fontes e telemetria de latência/tokens. |
| **50–70s** | Assistente IA → perguntar *"Simule a alocação..."* ou usar Simulador Rápido | Tool Calling (`@Tool`) em modo somente leitura → card **Simulação — não gravada** → modal obrigatório de **confirmação manual** antes de `POST /alocacoes`. |
| **70–80s** | Assistente IA → perguntar *"Receita de bolo de cenoura"* | Guardrail `allowEmptyContext(false)`: recusa segura sem alucinação (`Sem evidências na base`). |
| **80–90s** | Trocar para `VISUALIZADOR` (ou mostrar `docs/RELATORIO_AVALIACAO_IA.md` + CI verde) | RBAC via `ToolContext` + Trivy bloqueante + CodeQL + JaCoCo + 20/20 cenários aprovados. |
