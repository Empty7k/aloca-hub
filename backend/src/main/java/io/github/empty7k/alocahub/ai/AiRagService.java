package io.github.empty7k.alocahub.ai;

import io.github.empty7k.alocahub.config.AiConfig;
import io.github.empty7k.alocahub.dto.ai.AiAskRequestDTO;
import io.github.empty7k.alocahub.dto.ai.AiAskResponseDTO;
import io.github.empty7k.alocahub.dto.ai.AiFonteDTO;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.exception.AcessoNegadoException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.exception.ServicoIndisponivelException;
import io.github.empty7k.alocahub.service.AuditoriaService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.rag.Query;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter;
import org.springframework.ai.rag.retrieval.search.DocumentRetriever;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AiRagService {

    private static final Pattern STATUS_PATTERN = Pattern.compile("^[A-Z_]{2,30}$");

    private static final Set<String> ROLES_ACESSO_RECRUTAMENTO = Set.of(
            "ROLE_ADMIN", "ROLE_GESTOR", "ROLE_RECRUTADOR");

    static final PromptTemplate EMPTY_CONTEXT_PROMPT = new PromptTemplate("""
            Não foram encontrados registros relevantes na base do AlocaHub para responder à pergunta do usuário.
            Responda de forma educada e objetiva em português do Brasil informando que não há dados suficientes
            na base para responder com segurança. Não invente nomes, habilidades, datas, projetos ou IDs.
            """);

    private final ObjectProvider<ChatModel> chatModelProvider;
    private final ObjectProvider<VectorStore> vectorStoreProvider;
    private final AuditoriaService auditoriaService;
    private final double similarityThreshold;
    private final int defaultTopK;

    public AiRagService(
            ObjectProvider<ChatModel> chatModelProvider,
            ObjectProvider<VectorStore> vectorStoreProvider,
            AuditoriaService auditoriaService,
            @Value("${alocahub.ai.rag.similarity-threshold:0.45}") double similarityThreshold,
            @Value("${alocahub.ai.rag.default-top-k:5}") int defaultTopK) {
        this.chatModelProvider = chatModelProvider;
        this.vectorStoreProvider = vectorStoreProvider;
        this.auditoriaService = auditoriaService;
        this.similarityThreshold = similarityThreshold;
        this.defaultTopK = defaultTopK;
    }

    public AiAskResponseDTO perguntar(AiAskRequestDTO request) {
        ChatModel chatModel = chatModelProvider.getIfAvailable();
        VectorStore vectorStore = vectorStoreProvider.getIfAvailable();
        if (chatModel == null || vectorStore == null) {
            throw new ServicoIndisponivelException(
                    "Assistente de IA indisponível neste ambiente. Configure Ollama ou OpenAI.");
        }
        ChatClient chatClient = ChatClient.builder(chatModel)
                .defaultSystem(AiConfig.DEFAULT_SYSTEM_PROMPT)
                .build();

        boolean podeAcessarRecrutamento = usuarioPossuiAcessoRecrutamento();
        TipoDocumentoAi tipoFiltro = validarTipoOpcional(request.tipo());
        if (tipoFiltro == TipoDocumentoAi.CANDIDATO && !podeAcessarRecrutamento) {
            throw new AcessoNegadoException(
                    "Seu perfil não possui permissão para consultar dados de candidatos via assistente.");
        }
        String statusFiltro = validarStatusOpcional(request.status());
        int topK = request.topK() != null ? request.topK() : defaultTopK;

        Filter.Expression filterExpression = construirFiltro(tipoFiltro, statusFiltro, podeAcessarRecrutamento);

        VectorStoreDocumentRetriever.Builder retrieverBuilder = VectorStoreDocumentRetriever.builder()
                .vectorStore(vectorStore)
                .similarityThreshold(similarityThreshold)
                .topK(topK);
        if (filterExpression != null) {
            retrieverBuilder.filterExpression(filterExpression);
        }
        DocumentRetriever delegateRetriever = retrieverBuilder.build();

        List<Document> documentosRecuperados = new ArrayList<>();
        DocumentRetriever capturingRetriever = (Query query) -> {
            List<Document> encontrados = delegateRetriever.retrieve(query);
            documentosRecuperados.clear();
            documentosRecuperados.addAll(encontrados);
            return encontrados;
        };

        ContextualQueryAugmenter queryAugmenter = ContextualQueryAugmenter.builder()
                .allowEmptyContext(false)
                .emptyContextPromptTemplate(EMPTY_CONTEXT_PROMPT)
                .build();

        RetrievalAugmentationAdvisor ragAdvisor = RetrievalAugmentationAdvisor.builder()
                .documentRetriever(capturingRetriever)
                .queryAugmenter(queryAugmenter)
                .build();

        long inicio = System.currentTimeMillis();
        ChatResponse chatResponse = chatClient.prompt()
                .advisors(ragAdvisor)
                .user(request.pergunta().strip())
                .call()
                .chatResponse();
        long latenciaMs = System.currentTimeMillis() - inicio;

        String resposta = extrairConteudo(chatResponse);
        List<AiFonteDTO> fontes = documentosRecuperados.stream()
                .map(this::mapearFonte)
                .toList();
        boolean fundamentada = !fontes.isEmpty();

        Integer tokensEntrada = null;
        Integer tokensSaida = null;
        Integer tokensTotal = null;
        if (chatResponse != null && chatResponse.getMetadata() != null && chatResponse.getMetadata().getUsage() != null) {
            Usage usage = chatResponse.getMetadata().getUsage();
            tokensEntrada = usage.getPromptTokens();
            tokensSaida = usage.getCompletionTokens();
            tokensTotal = usage.getTotalTokens();
        }

        auditoriaService.registrar(
                AcaoAuditoria.CONSULTAR_IA,
                "AI_RAG",
                null,
                "Consulta RAG (fundamentada=" + fundamentada
                        + ", fontes=" + fontes.size()
                        + ", latenciaMs=" + latenciaMs
                        + ", tokensTotal=" + tokensTotal + ")");

        return new AiAskResponseDTO(
                resposta,
                fundamentada,
                fontes,
                latenciaMs,
                tokensEntrada,
                tokensSaida,
                tokensTotal
        );
    }

    private Filter.Expression construirFiltro(
            TipoDocumentoAi tipoFiltro,
            String statusFiltro,
            boolean podeAcessarRecrutamento) {
        FilterExpressionBuilder b = new FilterExpressionBuilder();
        FilterExpressionBuilder.Op op = null;

        if (!podeAcessarRecrutamento) {
            op = b.eq("visibilidade", AiIndexacaoService.VISIBILIDADE_INTERNO);
        }
        if (tipoFiltro != null) {
            FilterExpressionBuilder.Op tipoOp = b.eq("tipo", tipoFiltro.name());
            op = (op == null) ? tipoOp : b.and(op, tipoOp);
        }
        if (statusFiltro != null) {
            FilterExpressionBuilder.Op statusOp = b.eq("status", statusFiltro);
            op = (op == null) ? statusOp : b.and(op, statusOp);
        }
        return op != null ? op.build() : null;
    }

    private TipoDocumentoAi validarTipoOpcional(String tipo) {
        if (tipo == null || tipo.isBlank()) {
            return null;
        }
        try {
            return TipoDocumentoAi.valueOf(tipo.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new RequisicaoInvalidaException(
                    "Tipo inválido para filtro de IA. Valores permitidos: COLABORADOR, CANDIDATO, VAGA.");
        }
    }

    private String validarStatusOpcional(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalizado = status.strip().toUpperCase(Locale.ROOT);
        if (!STATUS_PATTERN.matcher(normalizado).matches()) {
            throw new RequisicaoInvalidaException("Status inválido para filtro de IA.");
        }
        return normalizado;
    }

    private boolean usuarioPossuiAcessoRecrutamento() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        Set<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        return authorities.stream().anyMatch(ROLES_ACESSO_RECRUTAMENTO::contains);
    }

    private AiFonteDTO mapearFonte(Document doc) {
        Map<String, Object> metadata = doc.getMetadata();
        return new AiFonteDTO(
                doc.getId(),
                String.valueOf(metadata.getOrDefault("tipo", "")),
                String.valueOf(metadata.getOrDefault("entidadeId", "")),
                String.valueOf(metadata.getOrDefault("titulo", "")),
                doc.getScore(),
                metadata
        );
    }

    private String extrairConteudo(ChatResponse response) {
        if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
            return "Não foi possível gerar uma resposta no momento.";
        }
        String text = response.getResult().getOutput().getText();
        return text != null ? text : "";
    }
}
