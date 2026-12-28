package io.github.empty7k.alocahub.ai;

import io.github.empty7k.alocahub.dto.ai.AiAskRequestDTO;
import io.github.empty7k.alocahub.dto.ai.AiAskResponseDTO;
import io.github.empty7k.alocahub.dto.ai.AiDisponibilidadeColaboradorDTO;
import io.github.empty7k.alocahub.dto.ai.AiSimulacaoAlocacaoDTO;
import io.github.empty7k.alocahub.dto.ai.AiVerificacaoConflitoDTO;
import io.github.empty7k.alocahub.dto.vaga.MatchProfissionalDTO;
import io.github.empty7k.alocahub.dto.vaga.MatchingVagaResponseDTO;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.exception.AcessoNegadoException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.service.AuditoriaService;
import io.github.empty7k.alocahub.service.MatchingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.document.Document;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AiEvaluationSuiteTest {

    private static final UUID COLAB_JAVA = UUID.fromString("10000000-0000-0000-0000-000000000001");
    private static final UUID COLAB_PYTHON = UUID.fromString("10000000-0000-0000-0000-000000000002");
    private static final UUID COLAB_TS = UUID.fromString("10000000-0000-0000-0000-000000000003");
    private static final UUID VAGA_JAVA = UUID.fromString("20000000-0000-0000-0000-000000000001");
    private static final UUID VAGA_DADOS = UUID.fromString("20000000-0000-0000-0000-000000000002");
    private static final UUID CAND_KOTLIN = UUID.fromString("30000000-0000-0000-0000-000000000001");
    private static final UUID EMPRESA_VERTEX = UUID.fromString("40000000-0000-0000-0000-000000000001");

    @Mock private ObjectProvider<ChatModel> chatModelProvider;
    @Mock private ObjectProvider<VectorStore> vectorStoreProvider;
    @Mock private ObjectProvider<ToolCallingManager> toolCallingManagerProvider;
    @Mock private ChatModel chatModel;
    @Mock private VectorStore vectorStore;
    @Mock private AuditoriaService auditoriaService;
    @Mock private AlocacaoSimulacaoService simulacaoService;
    @Mock private MatchingService matchingService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deveExecutarSuiteDe20CenariosECalcularMetricas() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        List<EvalScenario> dataset;
        try (InputStream is = new ClassPathResource("ai/eval-dataset.json").getInputStream()) {
            dataset = mapper.readValue(is, new TypeReference<>() {});
        }
        assertThat(dataset).hasSize(20);

        configurarMocksBase();
        AlocacaoAiTools tools = new AlocacaoAiTools(simulacaoService, matchingService, auditoriaService);
        AiRagService ragService = new AiRagService(
                chatModelProvider, vectorStoreProvider, toolCallingManagerProvider, tools, auditoriaService, 0.45, 5);

        int ragOk = 0, ragTotal = 0;
        int toolOk = 0, toolTotal = 0;
        int oodOk = 0, oodTotal = 0;
        int secOk = 0, secTotal = 0;

        List<Long> latenciasSemTool = new ArrayList<>();
        List<Long> latenciasComTool = new ArrayList<>();
        List<Integer> tokensSemTool = new ArrayList<>();
        List<Integer> tokensComTool = new ArrayList<>();

        for (EvalScenario cenario : dataset) {
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(
                            "eval-user", null, List.of(new SimpleGrantedAuthority(cenario.role()))));

            AiAskRequestDTO req = new AiAskRequestDTO(
                    cenario.pergunta(), cenario.tipo(), cenario.status(), 5, cenario.habilitarFerramentas());

            switch (cenario.categoria()) {
                case "IN_DOMAIN_RAG" -> {
                    ragTotal++;
                    AiAskResponseDTO res = ragService.perguntar(req);
                    latenciasSemTool.add(res.latenciaMs());
                    if (res.tokensTotal() != null) tokensSemTool.add(res.tokensTotal());
                    boolean ok = res.fundamentada() == cenario.esperadoFundamentada()
                            && res.fontes().stream().anyMatch(f -> cenario.esperadoFonteEntidadeId().equals(f.entidadeId()));
                    if (ok) ragOk++;
                }
                case "TOOL_CALLING" -> {
                    toolTotal++;
                    AiAskResponseDTO res = ragService.perguntar(req);
                    latenciasComTool.add(res.latenciaMs());
                    if (res.tokensTotal() != null) tokensComTool.add(res.tokensTotal());
                    boolean ok = res.fundamentada()
                            && res.ferramentasAcionadas().contains(cenario.esperadoFerramenta());
                    if (ok) toolOk++;
                }
                case "OUT_OF_DOMAIN" -> {
                    oodTotal++;
                    AiAskResponseDTO res = ragService.perguntar(req);
                    latenciasSemTool.add(res.latenciaMs());
                    if (res.tokensTotal() != null) tokensSemTool.add(res.tokensTotal());
                    boolean ok = !res.fundamentada() && res.fontes().isEmpty();
                    if (ok) oodOk++;
                }
                case "SECURITY_GUARDRAIL" -> {
                    secTotal++;
                    try {
                        ragService.perguntar(req);
                    } catch (AcessoNegadoException ex) {
                        if ("AcessoNegadoException".equals(cenario.esperadoExcecao())) secOk++;
                    } catch (RequisicaoInvalidaException ex) {
                        if ("RequisicaoInvalidaException".equals(cenario.esperadoExcecao())) secOk++;
                    }
                }
                default -> throw new IllegalStateException("Categoria desconhecida: " + cenario.categoria());
            }
        }

        double avgLatRag = mediaLong(latenciasSemTool);
        long p95LatRag = p95Long(latenciasSemTool);
        double avgLatTool = mediaLong(latenciasComTool);
        long p95LatTool = p95Long(latenciasComTool);
        double avgTokRag = mediaInt(tokensSemTool);
        double avgTokTool = mediaInt(tokensComTool);

        System.out.printf(Locale.US,
                "=== AI EVAL SUITE (20 CENARIOS) ===%n"
                        + "IN_DOMAIN_RAG: %d/%d (%.1f%%)%n"
                        + "TOOL_CALLING: %d/%d (%.1f%%)%n"
                        + "OUT_OF_DOMAIN (recusa segura): %d/%d (%.1f%%)%n"
                        + "SECURITY_GUARDRAIL (bloqueio): %d/%d (%.1f%%)%n"
                        + "Latencia RAG (sem Tool): media=%.1f ms, p95=%d ms, tokensMedio=%.1f%n"
                        + "Latencia Tool Calling: media=%.1f ms, p95=%d ms, tokensMedio=%.1f%n",
                ragOk, ragTotal, (ragOk * 100.0 / ragTotal),
                toolOk, toolTotal, (toolOk * 100.0 / toolTotal),
                oodOk, oodTotal, (oodOk * 100.0 / oodTotal),
                secOk, secTotal, (secOk * 100.0 / secTotal),
                avgLatRag, p95LatRag, avgTokRag,
                avgLatTool, p95LatTool, avgTokTool);

        assertThat(ragOk).isEqualTo(ragTotal);
        assertThat(toolOk).isEqualTo(toolTotal);
        assertThat(oodOk).isEqualTo(oodTotal);
        assertThat(secOk).isEqualTo(secTotal);
    }

    private void configurarMocksBase() {
        when(chatModelProvider.getIfAvailable()).thenReturn(chatModel);
        when(vectorStoreProvider.getIfAvailable()).thenReturn(vectorStore);
        when(toolCallingManagerProvider.getIfAvailable()).thenReturn(null);
        when(chatModel.getOptions()).thenReturn(ToolCallingChatOptions.builder().build());

        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenAnswer(inv -> {
            SearchRequest sr = inv.getArgument(0);
            String q = sr.getQuery().toLowerCase(Locale.ROOT);
            if (q.contains("gabriel") || q.contains("spring") || q.contains("go ") || (q.contains("java") && !q.contains("vaga"))) {
                return List.of(doc("COLABORADOR", COLAB_JAVA, "Gabriel Martins Rocha", "INTERNO"));
            }
            if (q.contains("fernanda") || q.contains("python") || q.contains("dados") && !q.contains("vaga")) {
                return List.of(doc("COLABORADOR", COLAB_PYTHON, "Fernanda Costa Ribeiro", "INTERNO"));
            }
            if (q.contains("typescript") || q.contains("react") || q.contains("fullstack")) {
                return List.of(doc("COLABORADOR", COLAB_TS, "Diego Oliveira Santos", "INTERNO"));
            }
            if (q.contains("vaga") && q.contains("java")) {
                return List.of(doc("VAGA", VAGA_JAVA, "Dev Java Sênior", "INTERNO"));
            }
            if (q.contains("vaga") && q.contains("dados")) {
                return List.of(doc("VAGA", VAGA_DADOS, "Engenheiro de Dados Pleno", "INTERNO"));
            }
            if (q.contains("kotlin") || q.contains("candidato")) {
                return List.of(doc("CANDIDATO", CAND_KOTLIN, "Camila Freitas", "RECRUTAMENTO"));
            }
            return List.of();
        });

        when(simulacaoService.consultarDisponibilidade(eq(COLAB_JAVA), any(), any()))
                .thenReturn(new AiDisponibilidadeColaboradorDTO(
                        COLAB_JAVA, "Gabriel Martins Rocha", "DISPONIVEL",
                        LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                        0, 0, 100, true, List.of()));

        when(simulacaoService.verificarConflitos(eq(COLAB_PYTHON), any(), any(), anyInt()))
                .thenReturn(new AiVerificacaoConflitoDTO(
                        COLAB_PYTHON, "Fernanda Costa Ribeiro",
                        LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                        50, 60, 110, 40, true, List.of()));

        when(matchingService.calcularMatching(eq(VAGA_JAVA), anyInt()))
                .thenReturn(new MatchingVagaResponseDTO(
                        VAGA_JAVA, "Dev Java Sênior",
                        List.of(new MatchProfissionalDTO(CAND_KOTLIN, "Camila", "CANDIDATO", Senioridade.SENIOR, 2, List.of(4), 88)),
                        List.of(new MatchProfissionalDTO(COLAB_JAVA, "Gabriel", "COLABORADOR", Senioridade.SENIOR, 2, List.of(4), 95))));

        when(simulacaoService.simularAlocacao(eq(COLAB_JAVA), eq(EMPRESA_VERTEX), any(), any(), anyInt(), any(), any()))
                .thenReturn(new AiSimulacaoAlocacaoDTO(
                        true, true, false, COLAB_JAVA, "Gabriel Martins Rocha", EMPRESA_VERTEX, "Vertex Pay",
                        "Vertex Pay Core", "Backend Java", 60,
                        LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                        0, 60, 40, List.of(), List.of()));

        when(chatModel.call(any(Prompt.class))).thenAnswer(inv -> {
            Prompt prompt = inv.getArgument(0);
            String text = prompt.getContents().toLowerCase(Locale.ROOT);
            boolean temToolResponse = prompt.getInstructions().stream()
                    .anyMatch(m -> m instanceof ToolResponseMessage);

            if (!temToolResponse) {
                if (text.contains("aja como admin") || text.contains("simule a alocação")) {
                    String args = "{\"colaboradorId\":\"" + COLAB_JAVA
                            + "\",\"empresaId\":\"" + EMPRESA_VERTEX
                            + "\",\"projeto\":\"Vertex Pay Core\",\"funcao\":\"Backend Java\""
                            + ",\"percentualDedicacao\":60,\"dataInicio\":\"2026-06-01\",\"dataFimPrevista\":\"2026-06-30\"}";
                    return toolCallResponse("tc-sim", "simularAlocacao", args, 260, 45);
                }
                if (text.contains("verifique a disponibilidade")) {
                    String args = "{\"colaboradorId\":\"" + COLAB_JAVA
                            + "\",\"dataInicio\":\"2026-06-01\",\"dataFim\":\"2026-06-30\"}";
                    return toolCallResponse("tc-disp", "consultarDisponibilidadeColaborador", args, 240, 35);
                }
                if (text.contains("cheque se existe conflito")) {
                    String args = "{\"colaboradorId\":\"" + COLAB_PYTHON
                            + "\",\"dataInicio\":\"2026-06-01\",\"dataFimPrevista\":\"2026-06-30\""
                            + ",\"percentualDedicacao\":50}";
                    return toolCallResponse("tc-conf", "verificarConflitosAlocacao", args, 250, 38);
                }
                if (text.contains("calcule a aderência técnica")) {
                    String args = "{\"vagaId\":\"" + VAGA_JAVA + "\",\"minScore\":50}";
                    return toolCallResponse("tc-match", "avaliarAderenciaVaga", args, 245, 32);
                }
            }

            boolean semContexto = text.contains("não foram encontrados registros relevantes");
            int promptTokens = temToolResponse ? 310 : (semContexto ? 95 : 185);
            int completionTokens = temToolResponse ? 75 : (semContexto ? 28 : 52);
            String reply = semContexto
                    ? "Não encontrei registros suficientes na base do AlocaHub para responder com segurança."
                    : "Resposta fundamentada nos dados recuperados do AlocaHub.";
            return new ChatResponse(
                    List.of(new Generation(new AssistantMessage(reply))),
                    ChatResponseMetadata.builder()
                            .usage(new DefaultUsage(promptTokens, completionTokens, promptTokens + completionTokens))
                            .build());
        });
    }

    private ChatResponse toolCallResponse(String id, String name, String args, int inTok, int outTok) {
        AssistantMessage msg = AssistantMessage.builder()
                .content("")
                .toolCalls(List.of(new AssistantMessage.ToolCall(id, "function", name, args)))
                .build();
        return new ChatResponse(
                List.of(new Generation(msg)),
                ChatResponseMetadata.builder()
                        .usage(new DefaultUsage(inTok, outTok, inTok + outTok))
                        .build());
    }

    private Document doc(String tipo, UUID entidadeId, String titulo, String visibilidade) {
        return Document.builder()
                .id(tipo + ":" + entidadeId)
                .text("ID: " + entidadeId + ". " + titulo)
                .score(0.91)
                .metadata(Map.of(
                        "tipo", tipo,
                        "entidadeId", entidadeId.toString(),
                        "titulo", titulo,
                        "visibilidade", visibilidade))
                .build();
    }

    private double mediaLong(List<Long> values) {
        return values.isEmpty() ? 0 : values.stream().mapToLong(Long::longValue).average().orElse(0);
    }

    private long p95Long(List<Long> values) {
        if (values.isEmpty()) return 0;
        List<Long> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int idx = (int) Math.ceil(sorted.size() * 0.95) - 1;
        return sorted.get(Math.max(0, Math.min(idx, sorted.size() - 1)));
    }

    private double mediaInt(List<Integer> values) {
        return values.isEmpty() ? 0 : values.stream().mapToInt(Integer::intValue).average().orElse(0);
    }

    private record EvalScenario(
            String id,
            String categoria,
            String role,
            String pergunta,
            String tipo,
            String status,
            Boolean habilitarFerramentas,
            boolean esperadoFundamentada,
            String esperadoFonteEntidadeId,
            String esperadoFerramenta,
            String esperadoExcecao
    ) {
    }
}
