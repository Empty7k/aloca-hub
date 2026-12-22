package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.candidatura.AtualizarEtapaCandidaturaRequestDTO;
import io.github.empty7k.alocahub.dto.candidatura.CandidaturaRequestDTO;
import io.github.empty7k.alocahub.dto.candidatura.CandidaturaResponseDTO;
import io.github.empty7k.alocahub.entity.CandidatoEntity;
import io.github.empty7k.alocahub.entity.CandidaturaEntity;
import io.github.empty7k.alocahub.entity.VagaEntity;
import io.github.empty7k.alocahub.enums.EtapaProcessoSeletivo;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import io.github.empty7k.alocahub.enums.StatusVaga;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.repository.CandidatoRepository;
import io.github.empty7k.alocahub.repository.CandidaturaRepository;
import io.github.empty7k.alocahub.repository.VagaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CandidaturaServiceTest {

    @Mock
    private CandidaturaRepository candidaturaRepository;
    @Mock
    private VagaRepository vagaRepository;
    @Mock
    private CandidatoRepository candidatoRepository;
    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private CandidaturaService candidaturaService;

    @Test
    void deveCriarCandidaturaColocarVagaEmAndamentoESincronizarCandidato() {
        UUID vagaId = UUID.randomUUID();
        UUID candId = UUID.randomUUID();
        VagaEntity vaga = VagaEntity.builder().id(vagaId).status(StatusVaga.ABERTA).build();
        CandidatoEntity candidato = CandidatoEntity.builder().id(candId).status(StatusCandidato.EM_ANALISE).build();

        when(vagaRepository.findById(vagaId)).thenReturn(Optional.of(vaga));
        when(candidatoRepository.findById(candId)).thenReturn(Optional.of(candidato));
        when(candidaturaRepository.existsByVagaIdAndCandidatoId(vagaId, candId)).thenReturn(false);
        when(candidaturaRepository.save(any(CandidaturaEntity.class))).thenAnswer(inv -> {
            CandidaturaEntity c = inv.getArgument(0);
            if (c.getId() == null) {
                c.setId(UUID.randomUUID());
            }
            return c;
        });

        CandidaturaResponseDTO criada = candidaturaService.criar(new CandidaturaRequestDTO(vagaId, candId, "Top"));
        assertThat(criada.etapa()).isEqualTo(EtapaProcessoSeletivo.TRIAGEM);
        assertThat(vaga.getStatus()).isEqualTo(StatusVaga.EM_ANDAMENTO);

        CandidaturaEntity entity = CandidaturaEntity.builder()
                .id(criada.id()).vaga(vaga).candidato(candidato).etapa(EtapaProcessoSeletivo.TRIAGEM).build();
        when(candidaturaRepository.findById(criada.id())).thenReturn(Optional.of(entity));

        candidaturaService.atualizarEtapa(
                criada.id(), new AtualizarEtapaCandidaturaRequestDTO(EtapaProcessoSeletivo.APROVADO, "Excelente"));

        assertThat(candidato.getStatus()).isEqualTo(StatusCandidato.APROVADO);
        verify(candidatoRepository).save(candidato);
    }

    @Test
    void deveRejeitarVagaFechadaCandidatoContratadoEDuplicidade() {
        UUID vagaId = UUID.randomUUID();
        UUID candId = UUID.randomUUID();
        when(vagaRepository.findById(vagaId))
                .thenReturn(Optional.of(VagaEntity.builder().id(vagaId).status(StatusVaga.FECHADA).build()));
        assertThatThrownBy(() -> candidaturaService.criar(new CandidaturaRequestDTO(vagaId, candId, null)))
                .isInstanceOf(RequisicaoInvalidaException.class);

        when(vagaRepository.findById(vagaId))
                .thenReturn(Optional.of(VagaEntity.builder().id(vagaId).status(StatusVaga.ABERTA).build()));
        when(candidatoRepository.findById(candId))
                .thenReturn(Optional.of(CandidatoEntity.builder().id(candId).status(StatusCandidato.CONTRATADO).build()));
        assertThatThrownBy(() -> candidaturaService.criar(new CandidaturaRequestDTO(vagaId, candId, null)))
                .isInstanceOf(RequisicaoInvalidaException.class);

        when(candidatoRepository.findById(candId))
                .thenReturn(Optional.of(CandidatoEntity.builder().id(candId).status(StatusCandidato.EM_ANALISE).build()));
        when(candidaturaRepository.existsByVagaIdAndCandidatoId(vagaId, candId)).thenReturn(true);
        assertThatThrownBy(() -> candidaturaService.criar(new CandidaturaRequestDTO(vagaId, candId, null)))
                .isInstanceOf(RecursoJaExisteException.class);
    }
}
