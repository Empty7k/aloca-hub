package io.github.empty7k.alocahub.ai;

import io.github.empty7k.alocahub.dto.ai.AiAderenciaVagaDTO;
import io.github.empty7k.alocahub.dto.ai.AiDisponibilidadeColaboradorDTO;
import io.github.empty7k.alocahub.dto.ai.AiSimulacaoAlocacaoDTO;
import io.github.empty7k.alocahub.dto.vaga.MatchProfissionalDTO;
import io.github.empty7k.alocahub.dto.vaga.MatchingVagaResponseDTO;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.exception.AcessoNegadoException;
import io.github.empty7k.alocahub.service.AuditoriaService;
import io.github.empty7k.alocahub.service.MatchingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.model.ToolContext;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlocacaoAiToolsTest {

    @Mock private AlocacaoSimulacaoService simulacaoService;
    @Mock private MatchingService matchingService;
    @Mock private AuditoriaService auditoriaService;

    @InjectMocks
    private AlocacaoAiTools tools;

    private ToolContext criarContexto(
            UUID usuarioId,
            Set<String> roles,
            List<String> acionadas,
            List<AiSimulacaoAlocacaoDTO> simulacoes) {
        return new ToolContext(Map.of(
                AiToolContextKeys.USUARIO_ID, usuarioId,
                AiToolContextKeys.ROLES, roles,
                AiToolContextKeys.FERRAMENTAS_ACIONADAS, acionadas,
                AiToolContextKeys.SIMULACOES, simulacoes
        ));
    }

    @Test
    void deveFalharFechadoQuandoToolContextAusente() {
        String id = UUID.randomUUID().toString();
        assertThatThrownBy(() -> tools.consultarDisponibilidadeColaborador(id, null, null, null))
                .isInstanceOf(AcessoNegadoException.class);
        assertThatThrownBy(() -> tools.consultarDisponibilidadeColaborador(
                id, null, null, new ToolContext(Map.of())))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void deveConsultarDisponibilidadeEAuditarExecucao() {
        UUID userId = UUID.randomUUID();
        UUID colabId = UUID.randomUUID();
        List<String> acionadas = new ArrayList<>();
        ToolContext ctx = criarContexto(userId, Set.of("ROLE_VISUALIZADOR"), acionadas, new ArrayList<>());

        AiDisponibilidadeColaboradorDTO dto = new AiDisponibilidadeColaboradorDTO(
                colabId, "Elena", "DISPONIVEL",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                0, 0, 100, true, List.of());
        when(simulacaoService.consultarDisponibilidade(
                colabId, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30)))
                .thenReturn(dto);

        AiDisponibilidadeColaboradorDTO res = tools.consultarDisponibilidadeColaborador(
                colabId.toString(), "2026-06-01", "2026-06-30", ctx);

        assertThat(res.disponivelNoPeriodo()).isTrue();
        assertThat(acionadas).containsExactly("consultarDisponibilidadeColaborador");
        verify(auditoriaService).registrarComUsuario(
                eq(userId), eq(AcaoAuditoria.EXECUTAR_FERRAMENTA_IA),
                eq("AI_TOOL"), eq("consultarDisponibilidadeColaborador"), contains("disponivel=true"));
    }

    @Test
    void deveOmitirCandidatosParaVisualizadorEExibirParaGestor() {
        UUID userId = UUID.randomUUID();
        UUID vagaId = UUID.randomUUID();
        MatchingVagaResponseDTO matching = new MatchingVagaResponseDTO(
                vagaId, "Dev Java",
                List.of(new MatchProfissionalDTO(UUID.randomUUID(), "Candidato Secreto", "CANDIDATO", Senioridade.SENIOR, 2, List.of(4), 95)),
                List.of(new MatchProfissionalDTO(UUID.randomUUID(), "Colab Interno", "COLABORADOR", Senioridade.SENIOR, 2, List.of(4), 90)));
        when(matchingService.calcularMatching(vagaId, 60)).thenReturn(matching);

        AiAderenciaVagaDTO visaoVisualizador = tools.avaliarAderenciaVaga(
                vagaId.toString(), 60, criarContexto(userId, Set.of("ROLE_VISUALIZADOR"), new ArrayList<>(), new ArrayList<>()));
        assertThat(visaoVisualizador.candidatosOmitidosPorPermissao()).isTrue();
        assertThat(visaoVisualizador.candidatos()).isEmpty();
        assertThat(visaoVisualizador.colaboradores()).hasSize(1);

        AiAderenciaVagaDTO visaoGestor = tools.avaliarAderenciaVaga(
                vagaId.toString(), 60, criarContexto(userId, Set.of("ROLE_GESTOR"), new ArrayList<>(), new ArrayList<>()));
        assertThat(visaoGestor.candidatosOmitidosPorPermissao()).isFalse();
        assertThat(visaoGestor.candidatos()).hasSize(1);
    }

    @Test
    void deveBloquearSimulacaoParaVisualizadorEPermitirParaGestor() {
        UUID userId = UUID.randomUUID();
        UUID colabId = UUID.randomUUID();
        UUID empId = UUID.randomUUID();

        ToolContext ctxVisualizador = criarContexto(
                userId, Set.of("ROLE_VISUALIZADOR"), new ArrayList<>(), new ArrayList<>());
        assertThatThrownBy(() -> tools.simularAlocacao(
                colabId.toString(), empId.toString(), "Projeto X", "Dev",
                50, "2026-06-01", "2026-06-30", ctxVisualizador))
                .isInstanceOf(AcessoNegadoException.class);
        verify(auditoriaService).registrarComUsuario(
                eq(userId), eq(AcaoAuditoria.EXECUTAR_FERRAMENTA_IA),
                eq("AI_TOOL"), eq("simularAlocacao"), contains("Acesso negado"));

        List<String> acionadas = new ArrayList<>();
        List<AiSimulacaoAlocacaoDTO> simulacoes = new ArrayList<>();
        ToolContext ctxGestor = criarContexto(userId, Set.of("ROLE_GESTOR"), acionadas, simulacoes);
        AiSimulacaoAlocacaoDTO simulacao = new AiSimulacaoAlocacaoDTO(
                true, true, false, colabId, "Elena", empId, "Acme", "Projeto X", "Dev",
                50, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                0, 50, 50, List.of(), List.of());
        when(simulacaoService.simularAlocacao(
                colabId, empId, "Projeto X", "Dev", 50,
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30)))
                .thenReturn(simulacao);

        AiSimulacaoAlocacaoDTO res = tools.simularAlocacao(
                colabId.toString(), empId.toString(), "Projeto X", "Dev",
                50, "2026-06-01", "2026-06-30", ctxGestor);

        assertThat(res.viavel()).isTrue();
        assertThat(res.requerConfirmacaoManual()).isTrue();
        assertThat(res.efetivada()).isFalse();
        assertThat(acionadas).containsExactly("simularAlocacao");
        assertThat(simulacoes).hasSize(1);
    }
}
