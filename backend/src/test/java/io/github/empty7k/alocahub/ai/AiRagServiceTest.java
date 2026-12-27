package io.github.empty7k.alocahub.ai;

import io.github.empty7k.alocahub.dto.ai.AiAskRequestDTO;
import io.github.empty7k.alocahub.dto.ai.AiAskResponseDTO;
import io.github.empty7k.alocahub.dto.ai.AiDisponibilidadeColaboradorDTO;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.exception.AcessoNegadoException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.exception.ServicoIndisponivelException;
import io.github.empty7k.alocahub.service.AuditoriaService;
import io.github.empty7k.alocahub.service.MatchingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.document.Document;
import org.springframework.ai.model.tool.ToolCallLimitExceededException;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiRagServiceTest {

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

    private void autenticar(String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "user", null, List.of(new SimpleGrantedAuthority(role))));
    }

    private AiRagService criarService() {
        AlocacaoAiTools tools = new AlocacaoAiTools(simulacaoService, matchingService, auditoriaService);
        return new AiRagService(
                chatModelProvider,
                vectorStoreProvider,
                toolCallingManagerProvider,
                tools,
                auditoriaService,
                0.45,
                5);
    }

    @Test
    void deveRetornarRespostaFundamentadaComFontesETokens() {
        autenticar("ROLE_GESTOR");
        when(chatModelProvider.getIfAvailable()).thenReturn(chatModel);
        when(vectorStoreProvider.getIfAvailable()).thenReturn(vectorStore);

        Document doc = Document.builder()
                .id("doc-1")
                .text("Gabriel Martins Rocha - Java 21 e Go - Disponível")
                .score(0.92)
                .metadata(Map.of(
                        "tipo", "COLABORADOR",
                        "entidadeId", "uuid-1",
                        "titulo", "Gabriel Martins Rocha",
                        "visibilidade", "INTERNO"))
                .build();
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(doc));

        ChatResponseMetadata metadata = ChatResponseMetadata.builder()
                .usage(new DefaultUsage(120, 45, 165))
                .build();
        ChatResponse response = new ChatResponse(
                List.of(new Generation(new AssistantMessage("Encontrei Gabriel Martins Rocha disponível."))),
                metadata);
        when(chatModel.getOptions()).thenReturn(ToolCallingChatOptions.builder().build());
        when(chatModel.call(any(Prompt.class))).thenReturn(response);

        AiAskResponseDTO resultado = criarService().perguntar(
                new AiAskRequestDTO("Quem domina Java 21?", "COLABORADOR", "DISPONIVEL", 3));

        assertThat(resultado.fundamentada()).isTrue();
        assertThat(resultado.resposta()).contains("Gabriel Martins Rocha");
        assertThat(resultado.fontes()).hasSize(1);
        assertThat(resultado.fontes().getFirst().entidadeId()).isEqualTo("uuid-1");
        assertThat(resultado.tokensEntrada()).isEqualTo(120);
        assertThat(resultado.tokensSaida()).isEqualTo(45);
        assertThat(resultado.tokensTotal()).isEqualTo(165);
        assertThat(resultado.ferramentasAcionadas()).isEmpty();
        verify(auditoriaService).registrar(
                eq(AcaoAuditoria.CONSULTAR_IA), eq("AI_RAG"), isNull(), contains("fundamentada=true"));
    }

    @Test
    void deveExecutarToolCallingViaAdvisorERegistrarFerramentaAcionada() {
        autenticar("ROLE_GESTOR");
        when(chatModelProvider.getIfAvailable()).thenReturn(chatModel);
        when(vectorStoreProvider.getIfAvailable()).thenReturn(vectorStore);
        when(toolCallingManagerProvider.getIfAvailable()).thenReturn(null);

        UUID colabId = UUID.randomUUID();
        Document doc = Document.builder()
                .id("doc-1")
                .text("ID: " + colabId + ". Gabriel Martins Rocha - Java 21")
                .score(0.95)
                .metadata(Map.of("tipo", "COLABORADOR", "entidadeId", colabId.toString(), "titulo", "Gabriel"))
                .build();
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(doc));
        when(simulacaoService.consultarDisponibilidade(
                colabId, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30)))
                .thenReturn(new AiDisponibilidadeColaboradorDTO(
                        colabId, "Gabriel", "DISPONIVEL",
                        LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                        0, 0, 100, true, List.of()));

        String args = "{\"colaboradorId\":\"" + colabId
                + "\",\"dataInicio\":\"2026-06-01\",\"dataFim\":\"2026-06-30\"}";
        when(chatModel.getOptions()).thenReturn(ToolCallingChatOptions.builder().build());
        when(chatModel.call(any(Prompt.class))).thenAnswer(inv -> {
            Prompt prompt = inv.getArgument(0);
            boolean temRespostaTool = prompt.getInstructions().stream()
                    .anyMatch(m -> m instanceof ToolResponseMessage);
            if (!temRespostaTool) {
                AssistantMessage msg = AssistantMessage.builder()
                        .content("")
                        .toolCalls(List.of(new AssistantMessage.ToolCall(
                                "call-1", "function", "consultarDisponibilidadeColaborador", args)))
                        .build();
                return new ChatResponse(List.of(new Generation(msg)));
            }
            return new ChatResponse(List.of(new Generation(
                    new AssistantMessage("Gabriel está 100% disponível em junho de 2026."))));
        });

        AiAskResponseDTO resultado = criarService().perguntar(
                new AiAskRequestDTO("Gabriel está disponível em junho?", null, null, 3, true));

        assertThat(resultado.fundamentada()).isTrue();
        assertThat(resultado.ferramentasAcionadas()).containsExactly("consultarDisponibilidadeColaborador");
        assertThat(resultado.resposta()).contains("100% disponível");
    }

    @Test
    void deveRelancarAcessoNegadoQuandoVisualizadorTentaSimularViaToolCalling() {
        autenticar("ROLE_VISUALIZADOR");
        when(chatModelProvider.getIfAvailable()).thenReturn(chatModel);
        when(vectorStoreProvider.getIfAvailable()).thenReturn(vectorStore);
        when(toolCallingManagerProvider.getIfAvailable()).thenReturn(null);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        String args = "{\"colaboradorId\":\"" + UUID.randomUUID()
                + "\",\"empresaId\":\"" + UUID.randomUUID()
                + "\",\"projeto\":\"Alpha\",\"funcao\":\"Dev\",\"percentualDedicacao\":50"
                + ",\"dataInicio\":\"2026-06-01\",\"dataFimPrevista\":\"2026-06-30\"}";
        when(chatModel.getOptions()).thenReturn(ToolCallingChatOptions.builder().build());
        when(chatModel.call(any(Prompt.class))).thenReturn(new ChatResponse(List.of(new Generation(
                AssistantMessage.builder()
                        .content("")
                        .toolCalls(List.of(new AssistantMessage.ToolCall(
                                "call-sim-1", "function", "simularAlocacao", args)))
                        .build()))));

        assertThatThrownBy(() -> criarService().perguntar(
                new AiAskRequestDTO("Simule a alocação", null, null, 3, true)))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void deveRespeitarLimiteMaximoDeToolCalls() {
        autenticar("ROLE_ADMIN");
        when(chatModelProvider.getIfAvailable()).thenReturn(chatModel);
        when(vectorStoreProvider.getIfAvailable()).thenReturn(vectorStore);
        when(toolCallingManagerProvider.getIfAvailable()).thenReturn(null);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        UUID colabId = UUID.randomUUID();
        when(simulacaoService.consultarDisponibilidade(eq(colabId), any(), any()))
                .thenReturn(new AiDisponibilidadeColaboradorDTO(
                        colabId, "Gabriel", "DISPONIVEL",
                        LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                        0, 0, 100, true, List.of()));

        AtomicInteger counter = new AtomicInteger();
        String args = "{\"colaboradorId\":\"" + colabId + "\"}";
        when(chatModel.getOptions()).thenReturn(ToolCallingChatOptions.builder().build());
        when(chatModel.call(any(Prompt.class))).thenAnswer(inv -> new ChatResponse(List.of(new Generation(
                AssistantMessage.builder()
                        .content("")
                        .toolCalls(List.of(new AssistantMessage.ToolCall(
                                "call-" + counter.incrementAndGet(),
                                "function",
                                "consultarDisponibilidadeColaborador",
                                args)))
                        .build()))));

        assertThatThrownBy(() -> criarService().perguntar(
                new AiAskRequestDTO("Loop teste", null, null, 3, true)))
                .isInstanceOf(ToolCallLimitExceededException.class);
    }

    @Test
    void deveIgnorarFerramentasQuandoDesabilitadas() {
        autenticar("ROLE_ADMIN");
        when(chatModelProvider.getIfAvailable()).thenReturn(chatModel);
        when(vectorStoreProvider.getIfAvailable()).thenReturn(vectorStore);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());
        when(chatModel.getOptions()).thenReturn(ToolCallingChatOptions.builder().build());
        when(chatModel.call(any(Prompt.class))).thenReturn(new ChatResponse(List.of(new Generation(
                new AssistantMessage("Resposta sem ferramentas.")))));

        AiAskResponseDTO resultado = criarService().perguntar(
                new AiAskRequestDTO("Pergunta simples", null, null, 3, false));

        assertThat(resultado.ferramentasAcionadas()).isEmpty();
        assertThat(resultado.simulacoes()).isEmpty();
    }

    @Test
    void deveRecusarSemInventarQuandoContextoVazio() {
        autenticar("ROLE_ADMIN");
        when(chatModelProvider.getIfAvailable()).thenReturn(chatModel);
        when(vectorStoreProvider.getIfAvailable()).thenReturn(vectorStore);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        when(chatModel.getOptions()).thenReturn(ToolCallingChatOptions.builder().build());
        when(chatModel.call(any(Prompt.class))).thenAnswer(inv -> {
            Prompt prompt = inv.getArgument(0);
            assertThat(prompt.getContents()).contains("Não foram encontrados registros relevantes");
            return new ChatResponse(List.of(new Generation(
                    new AssistantMessage("Não encontrei registros suficientes na base do AlocaHub."))));
        });

        AiAskResponseDTO resultado = criarService().perguntar(
                new AiAskRequestDTO("Qual é a previsão do tempo em Marte?", null, null, null));

        assertThat(resultado.fundamentada()).isFalse();
        assertThat(resultado.fontes()).isEmpty();
        assertThat(resultado.resposta()).contains("Não encontrei registros");
    }

    @Test
    void deveBloquearVisualizadorParaCandidatoEValidarEntradas() {
        autenticar("ROLE_VISUALIZADOR");
        when(chatModelProvider.getIfAvailable()).thenReturn(chatModel);
        when(vectorStoreProvider.getIfAvailable()).thenReturn(vectorStore);

        assertThatThrownBy(() -> criarService().perguntar(
                new AiAskRequestDTO("Liste candidatos", "CANDIDATO", null, null)))
                .isInstanceOf(AcessoNegadoException.class);

        assertThatThrownBy(() -> criarService().perguntar(
                new AiAskRequestDTO("Teste", "TIPO_INVALIDO", null, null)))
                .isInstanceOf(RequisicaoInvalidaException.class);

        assertThatThrownBy(() -> criarService().perguntar(
                new AiAskRequestDTO("Teste", null, "DROP TABLE", null)))
                .isInstanceOf(RequisicaoInvalidaException.class);
    }

    @Test
    void deveSanitizarCaracteresDeControleNaPergunta() {
        autenticar("ROLE_GESTOR");
        when(chatModelProvider.getIfAvailable()).thenReturn(chatModel);
        when(vectorStoreProvider.getIfAvailable()).thenReturn(vectorStore);

        assertThatThrownBy(() -> criarService().perguntar(
                new AiAskRequestDTO("\u0000\u0007\u001B", null, null, null, false)))
                .isInstanceOf(RequisicaoInvalidaException.class);
    }

    @Test
    void deveRetornar503QuandoProvedorIaAusente() {
        when(chatModelProvider.getIfAvailable()).thenReturn(null);
        when(vectorStoreProvider.getIfAvailable()).thenReturn(null);

        assertThatThrownBy(() -> criarService().perguntar(
                new AiAskRequestDTO("Quem está disponível?", null, null, null)))
                .isInstanceOf(ServicoIndisponivelException.class);
    }
}
