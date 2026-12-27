package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.candidato.CandidatoRequestDTO;
import io.github.empty7k.alocahub.dto.candidato.CandidatoResponseDTO;
import io.github.empty7k.alocahub.entity.CandidatoEntity;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.repository.CandidatoRepository;
import io.github.empty7k.alocahub.repository.CursoRepository;
import io.github.empty7k.alocahub.repository.InstituicaoRepository;
import io.github.empty7k.alocahub.repository.LinguagemRepository;
import io.github.empty7k.alocahub.repository.TrilhaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CandidatoServiceTest {

    @Mock
    private CandidatoRepository candidatoRepository;
    @Mock
    private TrilhaRepository trilhaRepository;
    @Mock
    private CursoRepository cursoRepository;
    @Mock
    private InstituicaoRepository instituicaoRepository;
    @Mock
    private LinguagemRepository linguagemRepository;
    @Mock
    private AuditoriaService auditoriaService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private CandidatoService candidatoService;

    @Test
    void deveCriarCandidatoComRelacionamentos() {
        CandidatoRequestDTO request = new CandidatoRequestDTO(
                "João Silva", "Joao@Email.com", "11999998888", null,
                Senioridade.PLENO, null, 2, null, null, Set.of(4), "Ótimo perfil");

        when(candidatoRepository.existsByEmailIgnoreCase("joao@email.com")).thenReturn(false);
        when(trilhaRepository.findById(2)).thenReturn(Optional.of(TrilhaEntity.builder().id(2).nome("Backend").build()));
        when(linguagemRepository.findAllById(Set.of(4))).thenReturn(List.of(LinguagemEntity.builder().id(4).nome("Java").build()));
        when(candidatoRepository.save(any(CandidatoEntity.class))).thenAnswer(inv -> {
            CandidatoEntity c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        CandidatoResponseDTO criado = candidatoService.criar(request);

        assertThat(criado.status()).isEqualTo(StatusCandidato.EM_ANALISE);
        assertThat(criado.trilhaId()).isEqualTo(2);
        assertThat(criado.linguagemIds()).containsExactly(4);
    }

    @Test
    void deveRejeitarEmailDuplicadoELinguagemInexistente() {
        CandidatoRequestDTO dup = new CandidatoRequestDTO(
                "João", "joao@email.com", null, null, Senioridade.JUNIOR, null, null, null, null, null, null);
        when(candidatoRepository.existsByEmailIgnoreCase("joao@email.com")).thenReturn(true);
        assertThatThrownBy(() -> candidatoService.criar(dup))
                .isInstanceOf(RecursoJaExisteException.class);

        CandidatoRequestDTO langInvalida = new CandidatoRequestDTO(
                "Maria", "maria@email.com", null, null, Senioridade.SENIOR, null, null, null, null, Set.of(99, 100), null);
        when(candidatoRepository.existsByEmailIgnoreCase("maria@email.com")).thenReturn(false);
        when(linguagemRepository.findAllById(Set.of(99, 100))).thenReturn(List.of(LinguagemEntity.builder().id(99).build()));
        assertThatThrownBy(() -> candidatoService.criar(langInvalida))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
