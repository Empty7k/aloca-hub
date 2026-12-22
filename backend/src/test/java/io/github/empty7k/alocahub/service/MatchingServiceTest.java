package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.vaga.MatchingVagaResponseDTO;
import io.github.empty7k.alocahub.entity.CandidatoEntity;
import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.entity.VagaEntity;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.repository.CandidatoRepository;
import io.github.empty7k.alocahub.repository.ColaboradorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatchingServiceTest {

    @Mock
    private VagaService vagaService;
    @Mock
    private CandidatoRepository candidatoRepository;
    @Mock
    private ColaboradorRepository colaboradorRepository;

    @InjectMocks
    private MatchingService matchingService;

    @Test
    void deveCalcularScoreEOrdenarCandidatosEColaboradores() {
        UUID vagaId = UUID.randomUUID();
        TrilhaEntity backend = TrilhaEntity.builder().id(2).nome("Backend").build();
        LinguagemEntity java = LinguagemEntity.builder().id(4).nome("Java").build();
        LinguagemEntity python = LinguagemEntity.builder().id(10).nome("Python").build();

        VagaEntity vaga = VagaEntity.builder()
                .id(vagaId).titulo("Dev Backend Senior")
                .senioridade(Senioridade.SENIOR).trilha(backend)
                .linguagens(Set.of(java, python)).build();

        CandidatoEntity perfeito = CandidatoEntity.builder()
                .id(UUID.randomUUID()).nome("Ana Perfeita")
                .senioridade(Senioridade.SENIOR).trilha(backend)
                .status(StatusCandidato.EM_ANALISE).linguagens(Set.of(java, python)).build();

        CandidatoEntity parcial = CandidatoEntity.builder()
                .id(UUID.randomUUID()).nome("Bruno Parcial")
                .senioridade(Senioridade.PLENO).trilha(backend)
                .status(StatusCandidato.ENTREVISTA).linguagens(Set.of(java)).build();

        ColaboradorEntity disponivel = ColaboradorEntity.builder()
                .id(UUID.randomUUID()).nome("Carla Bench")
                .senioridade(Senioridade.SENIOR).trilha(backend)
                .status(StatusColaborador.DISPONIVEL).linguagens(Set.of(java)).build();

        when(vagaService.buscarEntidadePorId(vagaId)).thenReturn(vaga);
        when(candidatoRepository.findByStatusNotIn(List.of(StatusCandidato.REPROVADO, StatusCandidato.CONTRATADO)))
                .thenReturn(List.of(parcial, perfeito));
        when(colaboradorRepository.findByStatus(StatusColaborador.DISPONIVEL))
                .thenReturn(List.of(disponivel));

        MatchingVagaResponseDTO result = matchingService.calcularMatching(vagaId, 50);

        assertThat(result.candidatos()).hasSize(2);
        assertThat(result.candidatos().getFirst().nome()).isEqualTo("Ana Perfeita");
        assertThat(result.candidatos().getFirst().score()).isEqualTo(100);
        // Bruno: 15 (diff 1) + 25 (trilha) + 23 (round(45 * 1 / 2)) = 63
        assertThat(result.candidatos().get(1).score()).isEqualTo(63);
        assertThat(result.colaboradoresDisponiveis()).hasSize(1);
        // Carla: 30 + 25 + 23 = 78
        assertThat(result.colaboradoresDisponiveis().getFirst().score()).isEqualTo(78);
    }
}
