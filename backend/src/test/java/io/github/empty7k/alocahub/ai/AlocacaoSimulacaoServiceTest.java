package io.github.empty7k.alocahub.ai;

import io.github.empty7k.alocahub.dto.ai.AiDisponibilidadeColaboradorDTO;
import io.github.empty7k.alocahub.dto.ai.AiSimulacaoAlocacaoDTO;
import io.github.empty7k.alocahub.dto.ai.AiVerificacaoConflitoDTO;
import io.github.empty7k.alocahub.entity.AlocacaoEntity;
import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.entity.EmpresaEntity;
import io.github.empty7k.alocahub.enums.StatusAlocacao;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.repository.AlocacaoRepository;
import io.github.empty7k.alocahub.repository.ColaboradorRepository;
import io.github.empty7k.alocahub.repository.EmpresaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlocacaoSimulacaoServiceTest {

    @Mock private AlocacaoRepository alocacaoRepository;
    @Mock private ColaboradorRepository colaboradorRepository;
    @Mock private EmpresaRepository empresaRepository;

    @InjectMocks
    private AlocacaoSimulacaoService service;

    @Test
    void deveCalcularDisponibilidadeComSweepLineSemPersistir() {
        UUID colabId = UUID.randomUUID();
        LocalDate inicio = LocalDate.of(2026, 6, 1);
        LocalDate fim = LocalDate.of(2026, 6, 30);

        ColaboradorEntity colab = ColaboradorEntity.builder()
                .id(colabId).nome("Elena Dev").status(StatusColaborador.ALOCADO).build();
        EmpresaEntity emp = EmpresaEntity.builder()
                .id(UUID.randomUUID()).nomeFantasia("Vertex").ativa(true).build();

        // 50% de 01/06 a 15/06 e 50% de 16/06 a 30/06 -> pico real é 50%, não 100%!
        AlocacaoEntity a1 = AlocacaoEntity.builder()
                .id(UUID.randomUUID()).colaborador(colab).empresa(emp)
                .projeto("Alpha").funcao("Backend").percentualDedicacao(50)
                .dataInicio(LocalDate.of(2026, 6, 1))
                .dataFimPrevista(LocalDate.of(2026, 6, 15))
                .status(StatusAlocacao.ATIVA).build();
        AlocacaoEntity a2 = AlocacaoEntity.builder()
                .id(UUID.randomUUID()).colaborador(colab).empresa(emp)
                .projeto("Beta").funcao("Backend").percentualDedicacao(50)
                .dataInicio(LocalDate.of(2026, 6, 16))
                .dataFimPrevista(LocalDate.of(2026, 6, 30))
                .status(StatusAlocacao.PLANEJADA).build();

        when(colaboradorRepository.findById(colabId)).thenReturn(Optional.of(colab));
        when(alocacaoRepository.findConflitantesPorPeriodo(eq(colabId), eq(inicio), eq(fim)))
                .thenReturn(List.of(a1, a2));
        when(alocacaoRepository.somarDedicacaoAtivaPorColaboradores(List.of(colabId)))
                .thenReturn(List.<Object[]>of(new Object[]{colabId, 50L}));

        AiDisponibilidadeColaboradorDTO res = service.consultarDisponibilidade(colabId, inicio, fim);

        assertThat(res.ocupacaoAtualAtivaPercentual()).isEqualTo(50);
        assertThat(res.picoOcupacaoPeriodoPercentual()).isEqualTo(50);
        assertThat(res.capacidadeDisponivelPeriodoPercentual()).isEqualTo(50);
        assertThat(res.disponivelNoPeriodo()).isTrue();
        assertThat(res.alocacoesNoPeriodo()).hasSize(2);
        verify(alocacaoRepository, never()).save(any());
    }

    @Test
    void deveDetectarConflitoAcimaDe100Porcento() {
        UUID colabId = UUID.randomUUID();
        LocalDate inicio = LocalDate.of(2026, 7, 1);
        LocalDate fim = LocalDate.of(2026, 7, 31);

        ColaboradorEntity colab = ColaboradorEntity.builder()
                .id(colabId).nome("Elena Dev").status(StatusColaborador.ALOCADO).build();
        EmpresaEntity emp = EmpresaEntity.builder()
                .id(UUID.randomUUID()).nomeFantasia("Vertex").ativa(true).build();
        AlocacaoEntity existente = AlocacaoEntity.builder()
                .id(UUID.randomUUID()).colaborador(colab).empresa(emp)
                .projeto("Alpha").funcao("Backend").percentualDedicacao(70)
                .dataInicio(LocalDate.of(2026, 7, 5))
                .dataFimPrevista(LocalDate.of(2026, 7, 20))
                .status(StatusAlocacao.ATIVA).build();

        when(colaboradorRepository.findById(colabId)).thenReturn(Optional.of(colab));
        when(alocacaoRepository.findConflitantesPorPeriodo(eq(colabId), eq(inicio), eq(fim)))
                .thenReturn(List.of(existente));

        AiVerificacaoConflitoDTO res = service.verificarConflitos(colabId, inicio, fim, 40);

        assertThat(res.possuiConflito()).isTrue();
        assertThat(res.picoOcupacaoAtualPercentual()).isEqualTo(70);
        assertThat(res.picoOcupacaoProjetadoPercentual()).isEqualTo(110);
        assertThat(res.capacidadeMaximaDisponivelPercentual()).isEqualTo(30);
    }

    @Test
    void deveSimularAlocacaoViavelEInviavelSemGravarNoBanco() {
        UUID colabId = UUID.randomUUID();
        UUID empId = UUID.randomUUID();
        LocalDate inicio = LocalDate.of(2026, 8, 1);
        LocalDate fim = LocalDate.of(2026, 8, 31);

        ColaboradorEntity colabAtivo = ColaboradorEntity.builder()
                .id(colabId).nome("Carlos Silva").status(StatusColaborador.DISPONIVEL).build();
        EmpresaEntity empAtiva = EmpresaEntity.builder()
                .id(empId).nomeFantasia("Acme").ativa(true).build();

        when(colaboradorRepository.findById(colabId)).thenReturn(Optional.of(colabAtivo));
        when(empresaRepository.findById(empId)).thenReturn(Optional.of(empAtiva));
        when(alocacaoRepository.findConflitantesPorPeriodo(eq(colabId), eq(inicio), eq(fim)))
                .thenReturn(List.of());

        AiSimulacaoAlocacaoDTO viavel = service.simularAlocacao(
                colabId, empId, "Novo Portal", "Tech Lead", 90, inicio, fim);

        assertThat(viavel.viavel()).isTrue();
        assertThat(viavel.requerConfirmacaoManual()).isTrue();
        assertThat(viavel.efetivada()).isFalse();
        assertThat(viavel.capacidadeRestanteAposSimulacaoPercentual()).isEqualTo(10);
        assertThat(viavel.alertas()).anyMatch(a -> a.contains("alta ocupação"));

        // Agora com empresa inativa e colaborador inativo
        ColaboradorEntity colabInativo = ColaboradorEntity.builder()
                .id(colabId).nome("Carlos Silva").status(StatusColaborador.INATIVO).build();
        EmpresaEntity empInativa = EmpresaEntity.builder()
                .id(empId).nomeFantasia("Acme").ativa(false).build();
        when(colaboradorRepository.findById(colabId)).thenReturn(Optional.of(colabInativo));
        when(empresaRepository.findById(empId)).thenReturn(Optional.of(empInativa));

        AiSimulacaoAlocacaoDTO inviavel = service.simularAlocacao(
                colabId, empId, "Novo Portal", "Tech Lead", 50, inicio, null);

        assertThat(inviavel.viavel()).isFalse();
        assertThat(inviavel.efetivada()).isFalse();
        assertThat(inviavel.alertas())
                .anyMatch(a -> a.contains("Empresa inativa"))
                .anyMatch(a -> a.contains("Colaborador inativo"))
                .anyMatch(a -> a.contains("sem data fim prevista"));

        verify(alocacaoRepository, never()).save(any());
        verify(colaboradorRepository, never()).save(any());
    }

    @Test
    void deveValidarEntradasObrigatorias() {
        assertThatThrownBy(() -> service.verificarConflitos(
                UUID.randomUUID(), LocalDate.of(2026, 8, 1), LocalDate.of(2026, 7, 1), 50))
                .isInstanceOf(RequisicaoInvalidaException.class);
    }
}
