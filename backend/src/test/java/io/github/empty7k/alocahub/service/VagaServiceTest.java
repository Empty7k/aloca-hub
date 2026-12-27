package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.vaga.VagaRequestDTO;
import io.github.empty7k.alocahub.dto.vaga.VagaResponseDTO;
import io.github.empty7k.alocahub.entity.CargoEntity;
import io.github.empty7k.alocahub.entity.EmpresaEntity;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.entity.VagaEntity;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusVaga;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.repository.CargoRepository;
import io.github.empty7k.alocahub.repository.EmpresaRepository;
import io.github.empty7k.alocahub.repository.LinguagemRepository;
import io.github.empty7k.alocahub.repository.TrilhaRepository;
import io.github.empty7k.alocahub.repository.VagaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VagaServiceTest {

    @Mock
    private VagaRepository vagaRepository;
    @Mock
    private EmpresaRepository empresaRepository;
    @Mock
    private CargoRepository cargoRepository;
    @Mock
    private TrilhaRepository trilhaRepository;
    @Mock
    private LinguagemRepository linguagemRepository;
    @Mock
    private AuditoriaService auditoriaService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private VagaService vagaService;

    @Test
    void deveCriarEFecharVaga() {
        UUID empId = UUID.randomUUID();
        EmpresaEntity empresa = EmpresaEntity.builder().id(empId).ativa(true).build();
        CargoEntity cargo = CargoEntity.builder().id(1).nome("Dev Java").build();
        LinguagemEntity java = LinguagemEntity.builder().id(4).nome("Java").build();

        when(empresaRepository.findById(empId)).thenReturn(Optional.of(empresa));
        when(cargoRepository.findById(1)).thenReturn(Optional.of(cargo));
        when(linguagemRepository.findAllById(Set.of(4))).thenReturn(List.of(java));
        when(vagaRepository.save(any(VagaEntity.class))).thenAnswer(inv -> {
            VagaEntity v = inv.getArgument(0);
            if (v.getId() == null) {
                v.setId(UUID.randomUUID());
            }
            return v;
        });

        VagaRequestDTO request = new VagaRequestDTO(
                empId, 1, null, "  Dev Backend Java  ", "API REST",
                Senioridade.SENIOR, 2, null, LocalDate.of(2026, 12, 1), null, Set.of(4));
        VagaResponseDTO criada = vagaService.criar(request);

        assertThat(criada.titulo()).isEqualTo("Dev Backend Java");
        assertThat(criada.status()).isEqualTo(StatusVaga.ABERTA);
        assertThat(criada.quantidadePosicoes()).isEqualTo(2);
        assertThat(criada.linguagemIds()).containsExactly(4);

        VagaEntity aberta = VagaEntity.builder()
                .id(criada.id()).empresa(empresa).cargo(cargo).senioridade(Senioridade.SENIOR)
                .status(StatusVaga.ABERTA).dataAbertura(LocalDate.of(2026, 12, 1)).build();
        when(vagaRepository.findById(criada.id())).thenReturn(Optional.of(aberta));

        VagaResponseDTO fechada = vagaService.fechar(criada.id());
        assertThat(fechada.status()).isEqualTo(StatusVaga.FECHADA);
        assertThat(fechada.dataFechamento()).isNotNull();
    }

    @Test
    void deveRejeitarEmpresaInativaEDataFechamentoInvalida() {
        UUID empId = UUID.randomUUID();
        when(empresaRepository.findById(empId))
                .thenReturn(Optional.of(EmpresaEntity.builder().id(empId).ativa(false).build()));
        VagaRequestDTO req = new VagaRequestDTO(
                empId, 1, null, "Vaga", null, Senioridade.PLENO, 1, null,
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1), null);

        assertThatThrownBy(() -> vagaService.criar(req))
                .isInstanceOf(RequisicaoInvalidaException.class);

        when(empresaRepository.findById(empId))
                .thenReturn(Optional.of(EmpresaEntity.builder().id(empId).ativa(true).build()));
        when(cargoRepository.findById(1))
                .thenReturn(Optional.of(CargoEntity.builder().id(1).build()));

        assertThatThrownBy(() -> vagaService.criar(req))
                .isInstanceOf(RequisicaoInvalidaException.class);
    }
}
