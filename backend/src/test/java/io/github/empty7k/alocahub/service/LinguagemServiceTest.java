package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.repository.LinguagemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LinguagemServiceTest {

    @Mock
    private LinguagemRepository linguagemRepository;

    @InjectMocks
    private LinguagemService linguagemService;

    @Test
    void deveCriarLinguagemComNomeNormalizado() {
        LinguagemEntity entrada = LinguagemEntity.builder().nome("  Java  ").build();
        LinguagemEntity salva = LinguagemEntity.builder().id(1).nome("Java").build();

        when(linguagemRepository.existsByNomeIgnoreCase("Java")).thenReturn(false);
        when(linguagemRepository.save(any(LinguagemEntity.class))).thenReturn(salva);

        LinguagemEntity resultado = linguagemService.criar(entrada);

        assertThat(resultado.getId()).isEqualTo(1);
        assertThat(resultado.getNome()).isEqualTo("Java");
    }

    @Test
    void deveLancarConflitoAoCriarLinguagemDuplicada() {
        LinguagemEntity entrada = LinguagemEntity.builder().nome("Java").build();
        when(linguagemRepository.existsByNomeIgnoreCase("Java")).thenReturn(true);

        assertThatThrownBy(() -> linguagemService.criar(entrada))
                .isInstanceOf(RecursoJaExisteException.class)
                .hasMessage("Linguagem de programação já existente.");
    }

    @Test
    void deveLancarNaoEncontradoAoBuscarLinguagemInexistente() {
        when(linguagemRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> linguagemService.buscarPorId(99))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Linguagem de programação não encontrada.");
    }

    @Test
    void deveListarLinguagensComESemFiltro() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<LinguagemEntity> page = new PageImpl<>(List.of(LinguagemEntity.builder().id(1).nome("Java").build()));

        when(linguagemRepository.listarAtivos(pageable)).thenReturn(page);
        when(linguagemRepository.listarAtivosPorNome("ja", pageable)).thenReturn(page);

        assertThat(linguagemService.listar("", pageable).getContent()).hasSize(1);
        assertThat(linguagemService.listar(" ja ", pageable).getContent()).hasSize(1);
    }

    @Test
    void deveAtualizarLinguagem() {
        LinguagemEntity existente = LinguagemEntity.builder().id(1).nome("Java").build();
        LinguagemEntity novosDados = LinguagemEntity.builder().nome("  Kotlin ").build();

        when(linguagemRepository.findById(1)).thenReturn(Optional.of(existente));
        when(linguagemRepository.existsByNomeIgnoreCaseAndIdNot("Kotlin", 1)).thenReturn(false);
        when(linguagemRepository.save(existente)).thenReturn(existente);

        assertThat(linguagemService.atualizar(1, novosDados).getNome()).isEqualTo("Kotlin");
    }

    @Test
    void deveLancarConflitoAoAtualizarLinguagemDuplicada() {
        LinguagemEntity existente = LinguagemEntity.builder().id(1).nome("Java").build();
        LinguagemEntity novosDados = LinguagemEntity.builder().nome("Go").build();

        when(linguagemRepository.findById(1)).thenReturn(Optional.of(existente));
        when(linguagemRepository.existsByNomeIgnoreCaseAndIdNot("Go", 1)).thenReturn(true);

        assertThatThrownBy(() -> linguagemService.atualizar(1, novosDados))
                .isInstanceOf(RecursoJaExisteException.class)
                .hasMessage("Linguagem de programação já existente.");
    }

    @Test
    void deveExcluirLinguagem() {
        LinguagemEntity existente = LinguagemEntity.builder().id(1).nome("Java").build();
        when(linguagemRepository.findById(1)).thenReturn(Optional.of(existente));

        linguagemService.excluir(1);

        verify(linguagemRepository).delete(existente);
    }
}
