package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.alocacao.AlocacaoRequestDTO;
import io.github.empty7k.alocahub.dto.alocacao.AlocacaoResponseDTO;
import io.github.empty7k.alocahub.dto.alocacao.EncerrarAlocacaoRequestDTO;
import io.github.empty7k.alocahub.entity.AlocacaoEntity;
import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.entity.EmpresaEntity;
import io.github.empty7k.alocahub.enums.StatusAlocacao;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlocacaoServiceTest {

    @Mock
    private AlocacaoRepository alocacaoRepository;
    @Mock
    private ColaboradorRepository colaboradorRepository;
    @Mock
    private EmpresaRepository empresaRepository;
    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private AlocacaoService alocacaoService;

    @Test
    void deveCriarAlocacaoAtivaEMarcarColaboradorComoAlocado() {
        UUID colabId = UUID.randomUUID();
        UUID empId = UUID.randomUUID();
        ColaboradorEntity colaborador = ColaboradorEntity.builder().id(colabId).status(StatusColaborador.DISPONIVEL).build();
        EmpresaEntity empresa = EmpresaEntity.builder().id(empId).ativa(true).build();

        AlocacaoEntity existente = AlocacaoEntity.builder()
                .dataInicio(LocalDate.of(2026, 12, 1))
                .dataFimPrevista(LocalDate.of(2027, 6, 1))
                .percentualDedicacao(20)
                .status(StatusAlocacao.ATIVA)
                .build();

        AlocacaoRequestDTO request = new AlocacaoRequestDTO(
                colabId, empId, "Projeto X", "Backend Dev", 60,
                LocalDate.of(2026, 12, 1), LocalDate.of(2027, 6, 1), StatusAlocacao.ATIVA, null);

        when(colaboradorRepository.findById(colabId)).thenReturn(Optional.of(colaborador));
        when(empresaRepository.findById(empId)).thenReturn(Optional.of(empresa));
        when(alocacaoRepository.findConflitantesPorPeriodo(any(), any(), any())).thenReturn(List.of(existente));
        when(alocacaoRepository.save(any(AlocacaoEntity.class))).thenAnswer(inv -> {
            AlocacaoEntity e = inv.getArgument(0);
            e.setId(UUID.randomUUID());
            return e;
        });

        AlocacaoResponseDTO criada = alocacaoService.criar(request);

        assertThat(criada.status()).isEqualTo(StatusAlocacao.ATIVA);
        assertThat(colaborador.getStatus()).isEqualTo(StatusColaborador.ALOCADO);
        verify(colaboradorRepository).save(colaborador);
    }

    @Test
    void deveRejeitarDedicacaoAcimaDe100PorcentoNoPeriodo() {
        UUID colabId = UUID.randomUUID();
        UUID empId = UUID.randomUUID();
        when(colaboradorRepository.findById(colabId))
                .thenReturn(Optional.of(ColaboradorEntity.builder().id(colabId).status(StatusColaborador.ALOCADO).build()));
        when(empresaRepository.findById(empId))
                .thenReturn(Optional.of(EmpresaEntity.builder().id(empId).ativa(true).build()));
        AlocacaoEntity existente = AlocacaoEntity.builder()
                .dataInicio(LocalDate.of(2026, 12, 1))
                .dataFimPrevista(LocalDate.of(2027, 3, 1))
                .percentualDedicacao(70)
                .status(StatusAlocacao.ATIVA)
                .build();
        when(alocacaoRepository.findConflitantesPorPeriodo(any(), any(), any())).thenReturn(List.of(existente));

        AlocacaoRequestDTO request = new AlocacaoRequestDTO(
                colabId, empId, "Projeto Y", "Dev", 40,
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 5, 1), StatusAlocacao.ATIVA, null);

        assertThatThrownBy(() -> alocacaoService.criar(request))
                .isInstanceOf(RecursoJaExisteException.class)
                .hasMessageContaining("100%");
    }

    @Test
    void devePermitirPlanejarAlocacaoFuturaSemSobreposicaoEAtivarDepois() {
        UUID colabId = UUID.randomUUID();
        UUID empId = UUID.randomUUID();
        ColaboradorEntity colaborador = ColaboradorEntity.builder().id(colabId).status(StatusColaborador.ALOCADO).build();
        EmpresaEntity empresa = EmpresaEntity.builder().id(empId).ativa(true).build();

        AlocacaoEntity atual = AlocacaoEntity.builder()
                .dataInicio(LocalDate.of(2026, 12, 1))
                .dataFimPrevista(LocalDate.of(2026, 12, 31))
                .percentualDedicacao(100)
                .status(StatusAlocacao.ATIVA)
                .build();

        AlocacaoRequestDTO futura = new AlocacaoRequestDTO(
                colabId, empId, "Projeto Futuro", "Dev", 100,
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30), StatusAlocacao.PLANEJADA, null);

        when(colaboradorRepository.findById(colabId)).thenReturn(Optional.of(colaborador));
        when(empresaRepository.findById(empId)).thenReturn(Optional.of(empresa));
        when(alocacaoRepository.findConflitantesPorPeriodo(any(), any(), any())).thenReturn(List.of(atual));
        when(alocacaoRepository.save(any(AlocacaoEntity.class))).thenAnswer(inv -> {
            AlocacaoEntity e = inv.getArgument(0);
            if (e.getId() == null) {
                e.setId(UUID.randomUUID());
            }
            return e;
        });

        AlocacaoResponseDTO criada = alocacaoService.criar(futura);
        assertThat(criada.status()).isEqualTo(StatusAlocacao.PLANEJADA);

        AlocacaoEntity planejada = AlocacaoEntity.builder()
                .id(criada.id()).colaborador(colaborador).empresa(empresa)
                .dataInicio(LocalDate.of(2027, 1, 1)).dataFimPrevista(LocalDate.of(2027, 6, 30))
                .percentualDedicacao(100).status(StatusAlocacao.PLANEJADA).build();
        when(alocacaoRepository.findById(criada.id())).thenReturn(Optional.of(planejada));
        when(alocacaoRepository.findConflitantesPorPeriodoExcluindo(any(), any(), any(), any())).thenReturn(List.of());

        AlocacaoResponseDTO ativada = alocacaoService.ativar(criada.id());
        assertThat(ativada.status()).isEqualTo(StatusAlocacao.ATIVA);
    }

    @Test
    void deveRejeitarEmpresaInativaEDataInvalida() {
        UUID colabId = UUID.randomUUID();
        UUID empId = UUID.randomUUID();
        ColaboradorEntity ativo = ColaboradorEntity.builder().id(colabId).status(StatusColaborador.DISPONIVEL).build();
        EmpresaEntity inativa = EmpresaEntity.builder().id(empId).ativa(false).build();

        when(colaboradorRepository.findById(colabId)).thenReturn(Optional.of(ativo));
        when(empresaRepository.findById(empId)).thenReturn(Optional.of(inativa));
        AlocacaoRequestDTO req = new AlocacaoRequestDTO(
                colabId, empId, "P", "F", 50, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1), null, null);
        assertThatThrownBy(() -> alocacaoService.criar(req))
                .isInstanceOf(RequisicaoInvalidaException.class);

        when(empresaRepository.findById(empId))
                .thenReturn(Optional.of(EmpresaEntity.builder().id(empId).ativa(true).build()));
        assertThatThrownBy(() -> alocacaoService.criar(req))
                .isInstanceOf(RequisicaoInvalidaException.class);
    }

    @Test
    void deveEncerrarAlocacaoELiberarColaboradorQuandoSemOutrasAtivas() {
        UUID alocId = UUID.randomUUID();
        UUID colabId = UUID.randomUUID();
        ColaboradorEntity colaborador = ColaboradorEntity.builder().id(colabId).status(StatusColaborador.ALOCADO).build();
        EmpresaEntity empresa = EmpresaEntity.builder().id(UUID.randomUUID()).ativa(true).build();
        AlocacaoEntity alocacao = AlocacaoEntity.builder()
                .id(alocId).colaborador(colaborador).empresa(empresa)
                .dataInicio(LocalDate.of(2026, 12, 1)).status(StatusAlocacao.ATIVA).percentualDedicacao(100).build();

        when(alocacaoRepository.findById(alocId)).thenReturn(Optional.of(alocacao));
        when(alocacaoRepository.save(alocacao)).thenReturn(alocacao);
        when(alocacaoRepository.countByColaboradorIdAndStatus(colabId, StatusAlocacao.ATIVA)).thenReturn(0L);

        AlocacaoResponseDTO encerrada = alocacaoService.encerrar(
                alocId, new EncerrarAlocacaoRequestDTO(LocalDate.of(2026, 12, 20)));

        assertThat(encerrada.status()).isEqualTo(StatusAlocacao.ENCERRADA);
        assertThat(encerrada.dataFimReal()).isEqualTo(LocalDate.of(2026, 12, 20));
        assertThat(colaborador.getStatus()).isEqualTo(StatusColaborador.DISPONIVEL);
    }
}
