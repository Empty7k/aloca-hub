package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.repository.TrilhaRepository;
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
class TrilhaServiceTest {

    @Mock
    private TrilhaRepository trilhaRepository;

    @InjectMocks
    private TrilhaService trilhaService;

    @Test
    void deveCriarTrilhaComCamposNormalizados() {
        TrilhaEntity entrada = TrilhaEntity.builder()
                .nome("  Backend ")
                .descricao("  Desenvolvimento Back-end  ")
                .build();
        TrilhaEntity salva = TrilhaEntity.builder()
                .id(1).nome("Backend").descricao("Desenvolvimento Back-end").build();

        when(trilhaRepository.existsByNomeIgnoreCase("Backend")).thenReturn(false);
        when(trilhaRepository.save(any(TrilhaEntity.class))).thenReturn(salva);

        TrilhaEntity resultado = trilhaService.criar(entrada);

        assertThat(resultado.getId()).isEqualTo(1);
        assertThat(entrada.getNome()).isEqualTo("Backend");
        assertThat(entrada.getDescricao()).isEqualTo("Desenvolvimento Back-end");
    }

    @Test
    void deveLancarConflitoAoCriarTrilhaDuplicada() {
        TrilhaEntity entrada = TrilhaEntity.builder().nome("Backend").descricao("Desc").build();
        when(trilhaRepository.existsByNomeIgnoreCase("Backend")).thenReturn(true);

        assertThatThrownBy(() -> trilhaService.criar(entrada))
                .isInstanceOf(RecursoJaExisteException.class)
                .hasMessage("Trilha de desenvolvimento já existente.");
    }

    @Test
    void deveLancarNaoEncontradoAoBuscarTrilhaInexistente() {
        when(trilhaRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> trilhaService.buscarPorId(99))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Trilha de desenvolvimento não encontrada.");
    }

    @Test
    void deveListarTrilhasComESemFiltro() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<TrilhaEntity> page = new PageImpl<>(List.of(
                TrilhaEntity.builder().id(1).nome("Backend").descricao("Back-end").build()
        ));

        when(trilhaRepository.listarAtivos(pageable)).thenReturn(page);
        when(trilhaRepository.listarAtivosPorNome("back", pageable)).thenReturn(page);

        assertThat(trilhaService.listar(null, pageable).getContent()).hasSize(1);
        assertThat(trilhaService.listar(" back ", pageable).getContent()).hasSize(1);
    }

    @Test
    void deveAtualizarTrilha() {
        TrilhaEntity existente = TrilhaEntity.builder().id(1).nome("Backend").descricao("Antiga").build();
        TrilhaEntity novosDados = TrilhaEntity.builder().nome("  Cloud ").descricao("  Nova ").build();

        when(trilhaRepository.findById(1)).thenReturn(Optional.of(existente));
        when(trilhaRepository.existsByNomeIgnoreCaseAndIdNot("Cloud", 1)).thenReturn(false);
        when(trilhaRepository.save(existente)).thenReturn(existente);

        TrilhaEntity atualizada = trilhaService.atualizar(1, novosDados);

        assertThat(atualizada.getNome()).isEqualTo("Cloud");
        assertThat(atualizada.getDescricao()).isEqualTo("Nova");
    }

    @Test
    void deveLancarConflitoAoAtualizarTrilhaDuplicada() {
        TrilhaEntity existente = TrilhaEntity.builder().id(1).nome("Backend").descricao("Desc").build();
        TrilhaEntity novosDados = TrilhaEntity.builder().nome("Frontend").descricao("Desc").build();

        when(trilhaRepository.findById(1)).thenReturn(Optional.of(existente));
        when(trilhaRepository.existsByNomeIgnoreCaseAndIdNot("Frontend", 1)).thenReturn(true);

        assertThatThrownBy(() -> trilhaService.atualizar(1, novosDados))
                .isInstanceOf(RecursoJaExisteException.class)
                .hasMessage("Trilha de desenvolvimento já existente.");
    }

    @Test
    void deveExcluirTrilha() {
        TrilhaEntity existente = TrilhaEntity.builder().id(1).nome("Backend").descricao("Desc").build();
        when(trilhaRepository.findById(1)).thenReturn(Optional.of(existente));

        trilhaService.excluir(1);

        verify(trilhaRepository).delete(existente);
    }
}
