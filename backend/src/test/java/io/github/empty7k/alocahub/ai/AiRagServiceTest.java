package io.github.empty7k.alocahub.ai;

import io.github.empty7k.alocahub.dto.ai.AiAskRequestDTO;
import io.github.empty7k.alocahub.dto.ai.AiAskResponseDTO;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.exception.AcessoNegadoException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.exception.ServicoIndisponivelException;
import io.github.empty7k.alocahub.service.AuditoriaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;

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

    @Mock private ObjectProvider<ChatClient> chatClientProvider;
    @Mock private ObjectProvider<VectorStore> vectorStoreProvider;
    @Mock private ChatModel chatModel;
    @Mock private VectorStore vectorStore;
    @Mock private AuditoriaService auditoriaService;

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
        return new AiRagService(chatClientProvider, vectorStoreProvider, auditoriaService, 0.45, 5);
    }

    @Test
    void deveRetornarRespostaFundamentadaComFontesETokens() {
        autenticar("ROLE_GESTOR");
        when(chatClientProvider.getIfAvailable()).thenReturn(ChatClient.builder(chatModel).build());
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
        when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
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
        verify(auditoriaService).registrar(
                eq(AcaoAuditoria.CONSULTAR_IA), eq("AI_RAG"), isNull(), contains("fundamentada=true"));
    }

    @Test
    void deveRecusarSemInventarQuandoContextoVazio() {
        autenticar("ROLE_ADMIN");
        when(chatClientProvider.getIfAvailable()).thenReturn(ChatClient.builder(chatModel).build());
        when(vectorStoreProvider.getIfAvailable()).thenReturn(vectorStore);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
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
        when(chatClientProvider.getIfAvailable()).thenReturn(ChatClient.builder(chatModel).build());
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
    void deveRetornar503QuandoProvedorIaAusente() {
        when(chatClientProvider.getIfAvailable()).thenReturn(null);
        when(vectorStoreProvider.getIfAvailable()).thenReturn(null);

        assertThatThrownBy(() -> criarService().perguntar(
                new AiAskRequestDTO("Quem está disponível?", null, null, null)))
                .isInstanceOf(ServicoIndisponivelException.class);
    }
}
