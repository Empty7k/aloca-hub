package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.colaborador.ColaboradorRequestDTO;
import io.github.empty7k.alocahub.dto.colaborador.ColaboradorResponseDTO;
import io.github.empty7k.alocahub.entity.CandidatoEntity;
import io.github.empty7k.alocahub.entity.CargoEntity;
import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.repository.CandidatoRepository;
import io.github.empty7k.alocahub.repository.CargoRepository;
import io.github.empty7k.alocahub.repository.ColaboradorRepository;
import io.github.empty7k.alocahub.repository.LinguagemRepository;
import io.github.empty7k.alocahub.repository.TrilhaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ColaboradorServiceTest {

    @Mock
    private ColaboradorRepository colaboradorRepository;
    @Mock
    private CargoRepository cargoRepository;
    @Mock
    private TrilhaRepository trilhaRepository;
    @Mock
    private CandidatoRepository candidatoRepository;
    @Mock
    private LinguagemRepository linguagemRepository;
    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private ColaboradorService colaboradorService;

    @Test
    void deveCriarColaboradorEConverterCandidatoParaContratado() {
        UUID candidatoId = UUID.randomUUID();
        CandidatoEntity candidato = CandidatoEntity.builder()
                .id(candidatoId).nome("Ana").status(StatusCandidato.APROVADO).build();

        ColaboradorRequestDTO request = new ColaboradorRequestDTO(
                "Ana Souza", "Ana@Empresa.com", "11999990000", 1, null,
                candidatoId, Senioridade.SENIOR, null, LocalDate.of(2026, 12, 1), Set.of());

        when(colaboradorRepository.existsByEmailCorporativoIgnoreCase("ana@empresa.com")).thenReturn(false);
        when(cargoRepository.findById(1)).thenReturn(Optional.of(CargoEntity.builder().id(1).nome("Dev").build()));
        when(candidatoRepository.findById(candidatoId)).thenReturn(Optional.of(candidato));
        when(colaboradorRepository.save(any(ColaboradorEntity.class))).thenAnswer(inv -> {
            ColaboradorEntity e = inv.getArgument(0);
            e.setId(UUID.randomUUID());
            return e;
        });

        ColaboradorResponseDTO criado = colaboradorService.criar(request);

        assertThat(criado.status()).isEqualTo(StatusColaborador.DISPONIVEL);
        assertThat(candidato.getStatus()).isEqualTo(StatusCandidato.CONTRATADO);
        verify(candidatoRepository).save(candidato);
    }

    @Test
    void deveRejeitarEmailCorporativoDuplicado() {
        ColaboradorRequestDTO request = new ColaboradorRequestDTO(
                "Ana", "ana@empresa.com", null, 1, null, null,
                Senioridade.PLENO, null, LocalDate.of(2026, 12, 1), null);
        when(colaboradorRepository.existsByEmailCorporativoIgnoreCase("ana@empresa.com")).thenReturn(true);

        assertThatThrownBy(() -> colaboradorService.criar(request))
                .isInstanceOf(RecursoJaExisteException.class);
    }
}
