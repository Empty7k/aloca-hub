package io.github.empty7k.alocahub.ai;

import io.github.empty7k.alocahub.dto.ai.AiAderenciaVagaDTO;
import io.github.empty7k.alocahub.dto.ai.AiDisponibilidadeColaboradorDTO;
import io.github.empty7k.alocahub.dto.ai.AiSimulacaoAlocacaoDTO;
import io.github.empty7k.alocahub.dto.ai.AiVerificacaoConflitoDTO;
import io.github.empty7k.alocahub.dto.vaga.MatchingVagaResponseDTO;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.exception.AcessoNegadoException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.service.AuditoriaService;
import io.github.empty7k.alocahub.service.MatchingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlocacaoAiTools {

    static final Set<String> ROLES_LEITURA_INTERNA = Set.of(
            "ROLE_ADMIN", "ROLE_GESTOR", "ROLE_RECRUTADOR", "ROLE_VISUALIZADOR");

    static final Set<String> ROLES_RECRUTAMENTO_E_SIMULACAO = Set.of(
            "ROLE_ADMIN", "ROLE_GESTOR", "ROLE_RECRUTADOR");

    private final AlocacaoSimulacaoService alocacaoSimulacaoService;
    private final MatchingService matchingService;
    private final AuditoriaService auditoriaService;

    @Tool(
            name = "consultarDisponibilidadeColaborador",
            description = "Consulta a disponibilidade e ocupação de um colaborador interno em um período "
                    + "(datas no formato YYYY-MM-DD). Operação somente leitura."
    )
    @Transactional(readOnly = true)
    public AiDisponibilidadeColaboradorDTO consultarDisponibilidadeColaborador(
            @ToolParam(description = "UUID do colaborador interno") String colaboradorId,
            @ToolParam(required = false, description = "Data inicial no formato YYYY-MM-DD (padrão: hoje)") String dataInicio,
            @ToolParam(required = false, description = "Data final no formato YYYY-MM-DD (padrão: +30 dias)") String dataFim,
            ToolContext toolContext) {
        Set<String> roles = exigirAlgumaRole(toolContext, ROLES_LEITURA_INTERNA, "consultarDisponibilidadeColaborador",
                "Seu perfil não possui permissão para consultar disponibilidade de colaboradores.");

        UUID id = parseUuid(colaboradorId, "colaboradorId");
        LocalDate inicio = parseDataOpcional(dataInicio, "dataInicio");
        LocalDate fim = parseDataOpcional(dataFim, "dataFim");

        AiDisponibilidadeColaboradorDTO resultado = alocacaoSimulacaoService.consultarDisponibilidade(id, inicio, fim);
        registrarExecucao(
                toolContext,
                "consultarDisponibilidadeColaborador",
                "colaboradorId=" + id + ", disponivel=" + resultado.disponivelNoPeriodo()
                        + ", pico=" + resultado.picoOcupacaoPeriodoPercentual() + "% (" + roles.size() + " role(s))");
        return resultado;
    }

    @Tool(
            name = "verificarConflitosAlocacao",
            description = "Verifica se alocar um colaborador com um determinado percentual (1 a 100) em um período "
                    + "gera conflito acima de 100% de dedicação. Operação somente leitura."
    )
    @Transactional(readOnly = true)
    public AiVerificacaoConflitoDTO verificarConflitosAlocacao(
            @ToolParam(description = "UUID do colaborador interno") String colaboradorId,
            @ToolParam(description = "Data de início desejada no formato YYYY-MM-DD") String dataInicio,
            @ToolParam(required = false, description = "Data fim prevista no formato YYYY-MM-DD") String dataFimPrevista,
            @ToolParam(description = "Percentual de dedicação desejado (1 a 100)") Integer percentualDedicacao,
            ToolContext toolContext) {
        exigirAlgumaRole(toolContext, ROLES_LEITURA_INTERNA, "verificarConflitosAlocacao",
                "Seu perfil não possui permissão para verificar conflitos de alocação.");

        UUID id = parseUuid(colaboradorId, "colaboradorId");
        LocalDate inicio = parseDataObrigatoria(dataInicio, "dataInicio");
        LocalDate fim = parseDataOpcional(dataFimPrevista, "dataFimPrevista");
        if (percentualDedicacao == null) {
            throw new RequisicaoInvalidaException("O percentualDedicacao é obrigatório.");
        }

        AiVerificacaoConflitoDTO resultado = alocacaoSimulacaoService.verificarConflitos(
                id, inicio, fim, percentualDedicacao);
        registrarExecucao(
                toolContext,
                "verificarConflitosAlocacao",
                "colaboradorId=" + id + ", conflito=" + resultado.possuiConflito()
                        + ", picoProjetado=" + resultado.picoOcupacaoProjetadoPercentual() + "%");
        return resultado;
    }

    @Tool(
            name = "avaliarAderenciaVaga",
            description = "Calcula a aderência técnica (matching de stack, senioridade e trilha) para uma vaga "
                    + "específica. Candidatos só são exibidos para perfis com acesso a recrutamento."
    )
    @Transactional(readOnly = true)
    public AiAderenciaVagaDTO avaliarAderenciaVaga(
            @ToolParam(description = "UUID da vaga") String vagaId,
            @ToolParam(required = false, description = "Pontuação mínima de aderência (padrão: 50)") Integer minScore,
            ToolContext toolContext) {
        Set<String> roles = exigirAlgumaRole(toolContext, ROLES_LEITURA_INTERNA, "avaliarAderenciaVaga",
                "Seu perfil não possui permissão para avaliar aderência técnica a vagas.");

        UUID id = parseUuid(vagaId, "vagaId");
        int piso = minScore != null ? minScore : 50;
        boolean podeVerCandidatos = roles.stream().anyMatch(ROLES_RECRUTAMENTO_E_SIMULACAO::contains);

        MatchingVagaResponseDTO matching = matchingService.calcularMatching(id, piso);
        boolean omitidos = !podeVerCandidatos;

        AiAderenciaVagaDTO resultado = new AiAderenciaVagaDTO(
                matching.vagaId(),
                matching.tituloVaga(),
                Math.max(1, piso),
                omitidos,
                matching.colaboradoresDisponiveis(),
                omitidos ? List.of() : matching.candidatos()
        );
        registrarExecucao(
                toolContext,
                "avaliarAderenciaVaga",
                "vagaId=" + id + ", minScore=" + Math.max(1, piso) + ", candidatosOmitidos=" + omitidos);
        return resultado;
    }

    @Tool(
            name = "simularAlocacao",
            description = "Simula uma alocação de colaborador em um projeto/empresa sem gravar no banco de dados. "
                    + "Retorna viabilidade, conflitos e alertas; a efetivação exige confirmação manual do usuário."
    )
    @Transactional(readOnly = true)
    public AiSimulacaoAlocacaoDTO simularAlocacao(
            @ToolParam(description = "UUID do colaborador interno") String colaboradorId,
            @ToolParam(description = "UUID da empresa cliente") String empresaId,
            @ToolParam(description = "Nome do projeto") String projeto,
            @ToolParam(description = "Função desempenhada no projeto") String funcao,
            @ToolParam(description = "Percentual de dedicação desejado (1 a 100)") Integer percentualDedicacao,
            @ToolParam(description = "Data de início no formato YYYY-MM-DD") String dataInicio,
            @ToolParam(required = false, description = "Data fim prevista no formato YYYY-MM-DD") String dataFimPrevista,
            ToolContext toolContext) {
        exigirAlgumaRole(toolContext, ROLES_RECRUTAMENTO_E_SIMULACAO, "simularAlocacao",
                "Seu perfil não possui permissão para simular alocações.");

        UUID colabUuid = parseUuid(colaboradorId, "colaboradorId");
        UUID empresaUuid = parseUuid(empresaId, "empresaId");
        LocalDate inicio = parseDataObrigatoria(dataInicio, "dataInicio");
        LocalDate fim = parseDataOpcional(dataFimPrevista, "dataFimPrevista");
        if (percentualDedicacao == null) {
            throw new RequisicaoInvalidaException("O percentualDedicacao é obrigatório.");
        }

        AiSimulacaoAlocacaoDTO simulacao = alocacaoSimulacaoService.simularAlocacao(
                colabUuid, empresaUuid, projeto, funcao, percentualDedicacao, inicio, fim);
        adicionarSimulacaoAoContexto(toolContext, simulacao);
        registrarExecucao(
                toolContext,
                "simularAlocacao",
                "colaboradorId=" + colabUuid + ", empresaId=" + empresaUuid
                        + ", viavel=" + simulacao.viavel() + ", efetivada=false");
        return simulacao;
    }

    private Set<String> exigirAlgumaRole(
            ToolContext toolContext,
            Set<String> rolesPermitidas,
            String toolName,
            String mensagemNegacao) {
        Set<String> roles = extrairRoles(toolContext);
        boolean autorizado = roles.stream().anyMatch(rolesPermitidas::contains);
        if (!autorizado) {
            UUID usuarioId = extrairUsuarioId(toolContext);
            log.warn("AI tool negada por RBAC: tool={} usuarioId={}", toolName, usuarioId);
            auditoriaService.registrarComUsuario(
                    usuarioId,
                    AcaoAuditoria.EXECUTAR_FERRAMENTA_IA,
                    "AI_TOOL",
                    toolName,
                    "Acesso negado para perfil sem permissão");
            throw new AcessoNegadoException(mensagemNegacao);
        }
        return roles;
    }

    private Set<String> extrairRoles(ToolContext toolContext) {
        if (toolContext == null || toolContext.getContext() == null) {
            throw new AcessoNegadoException("Contexto de autenticação ausente para execução de ferramenta de IA.");
        }
        Object rawRoles = toolContext.getContext().get(AiToolContextKeys.ROLES);
        if (!(rawRoles instanceof Collection<?> collection) || collection.isEmpty()) {
            throw new AcessoNegadoException("Contexto de autenticação ausente para execução de ferramenta de IA.");
        }
        return collection.stream()
                .map(String::valueOf)
                .filter(s -> !s.isBlank())
                .collect(Collectors.toUnmodifiableSet());
    }

    private UUID extrairUsuarioId(ToolContext toolContext) {
        if (toolContext == null || toolContext.getContext() == null) {
            return null;
        }
        Object raw = toolContext.getContext().get(AiToolContextKeys.USUARIO_ID);
        if (raw instanceof UUID uuid) {
            return uuid;
        }
        if (raw instanceof String s && !s.isBlank()) {
            try {
                return UUID.fromString(s);
            } catch (IllegalArgumentException ex) {
                return null;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private void registrarExecucao(ToolContext toolContext, String toolName, String detalhe) {
        if (toolContext != null && toolContext.getContext() != null) {
            Object rawLista = toolContext.getContext().get(AiToolContextKeys.FERRAMENTAS_ACIONADAS);
            if (rawLista instanceof List<?> lista) {
                ((List<String>) lista).add(toolName);
            }
        }
        UUID usuarioId = extrairUsuarioId(toolContext);
        log.info("AI tool executada: tool={} usuarioId={} detalhe={}", toolName, usuarioId, detalhe);
        auditoriaService.registrarComUsuario(
                usuarioId,
                AcaoAuditoria.EXECUTAR_FERRAMENTA_IA,
                "AI_TOOL",
                toolName,
                detalhe);
    }

    @SuppressWarnings("unchecked")
    private void adicionarSimulacaoAoContexto(ToolContext toolContext, AiSimulacaoAlocacaoDTO simulacao) {
        if (toolContext != null && toolContext.getContext() != null) {
            Object rawSimulacoes = toolContext.getContext().get(AiToolContextKeys.SIMULACOES);
            if (rawSimulacoes instanceof List<?> lista) {
                ((List<AiSimulacaoAlocacaoDTO>) lista).add(simulacao);
            }
        }
    }

    private UUID parseUuid(String raw, String campo) {
        if (raw == null || raw.isBlank()) {
            throw new RequisicaoInvalidaException("O campo " + campo + " é obrigatório.");
        }
        try {
            return UUID.fromString(raw.strip());
        } catch (IllegalArgumentException ex) {
            throw new RequisicaoInvalidaException("O campo " + campo + " deve ser um UUID válido.");
        }
    }

    private LocalDate parseDataObrigatoria(String raw, String campo) {
        LocalDate data = parseDataOpcional(raw, campo);
        if (data == null) {
            throw new RequisicaoInvalidaException("O campo " + campo + " é obrigatório (formato YYYY-MM-DD).");
        }
        return data;
    }

    private LocalDate parseDataOpcional(String raw, String campo) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.strip());
        } catch (DateTimeParseException ex) {
            throw new RequisicaoInvalidaException(
                    "O campo " + campo + " deve estar no formato ISO YYYY-MM-DD.");
        }
    }
}
