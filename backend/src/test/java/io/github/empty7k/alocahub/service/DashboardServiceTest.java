package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.dashboard.DashboardResumoResponseDTO;
import io.github.empty7k.alocahub.entity.AlocacaoEntity;
import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.entity.EmpresaEntity;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusAlocacao;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.enums.StatusVaga;
import io.github.empty7k.alocahub.repository.AlocacaoRepository;
import io.github.empty7k.alocahub.repository.CandidatoRepository;
import io.github.empty7k.alocahub.repository.ColaboradorRepository;
import io.github.empty7k.alocahub.repository.EmpresaRepository;
import io.github.empty7k.alocahub.repository.VagaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private EmpresaRepository empresaRepository;
    @Mock
    private CandidatoRepository candidatoRepository;
    @Mock
    private ColaboradorRepository colaboradorRepository;
    @Mock
    private VagaRepository vagaRepository;
    @Mock
    private AlocacaoRepository alocacaoRepository;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void deveCalcularTaxaDeOcupacaoEKpis() {
        when(empresaRepository.countByAtivaTrue()).thenReturn(3L);
        when(candidatoRepository.count()).thenReturn(10L);
        when(colaboradorRepository.countByStatusNot(StatusColaborador.INATIVO)).thenReturn(4L);
        when(colaboradorRepository.countByStatus(StatusColaborador.DISPONIVEL)).thenReturn(1L);
        when(colaboradorRepository.countByStatus(StatusColaborador.ALOCADO)).thenReturn(3L);
        when(vagaRepository.countByStatusIn(List.of(StatusVaga.ABERTA, StatusVaga.EM_ANDAMENTO))).thenReturn(2L);
        when(alocacaoRepository.countByStatus(StatusAlocacao.ATIVA)).thenReturn(3L);
        when(alocacaoRepository.countByStatus(StatusAlocacao.PLANEJADA)).thenReturn(1L);
        when(colaboradorRepository.contarAtivosPorSenioridade())
                .thenReturn(List.<Object[]>of(new Object[]{Senioridade.SENIOR, 2L}, new Object[]{Senioridade.PLENO, 2L}));
        when(candidatoRepository.contarPorStatus())
                .thenReturn(List.<Object[]>of(new Object[]{StatusCandidato.EM_ANALISE, 6L}));
        when(alocacaoRepository.somarDedicacaoAtivaPorColaborador())
                .thenReturn(List.<Object[]>of(
                        new Object[]{UUID.randomUUID(), 100L},
                        new Object[]{UUID.randomUUID(), 60L},
                        new Object[]{UUID.randomUUID(), 100L}
                ));

        AlocacaoEntity vencendo = AlocacaoEntity.builder()
                .id(UUID.randomUUID())
                .colaborador(ColaboradorEntity.builder().id(UUID.randomUUID()).nome("Ana").build())
                .empresa(EmpresaEntity.builder().id(UUID.randomUUID()).nomeFantasia("Acme").build())
                .projeto("ERP")
                .dataFimPrevista(LocalDate.now().plusDays(10))
                .build();
        when(alocacaoRepository.findAlocacoesAtivasVencendoAte(any(), any())).thenReturn(List.of(vencendo));

        DashboardResumoResponseDTO resumo = dashboardService.obterResumo(30);

        assertThat(resumo.empresasAtivas()).isEqualTo(3L);
        assertThat(resumo.taxaOcupacaoPercentual()).isEqualTo(75.0);
        assertThat(resumo.colaboradoresPorSenioridade()).containsEntry("SENIOR", 2L);
        assertThat(resumo.candidatosPorStatus()).containsEntry("EM_ANALISE", 6L);
        assertThat(resumo.alocacoesProximasVencimento()).hasSize(1);
        assertThat(resumo.colaboradoresParcialmenteAlocados()).isEqualTo(1L);
        assertThat(resumo.colaboradoresTotalmenteAlocados()).isEqualTo(2L);
    }
}
