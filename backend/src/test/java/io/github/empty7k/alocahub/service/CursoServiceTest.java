package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.CursoEntity;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.repository.CursoRepository;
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
class CursoServiceTest {

    @Mock
    private CursoRepository cursoRepository;

    @InjectMocks
    private CursoService cursoService;

    @Test
    void deveCriarCursoComNomeNormalizado() {
        CursoEntity entrada = CursoEntity.builder().nome("  Ciência da Computação  ").build();
        CursoEntity salvo = CursoEntity.builder().id(1).nome("Ciência da Computação").build();

        when(cursoRepository.existsByNomeIgnoreCase("Ciência da Computação")).thenReturn(false);
        when(cursoRepository.save(any(CursoEntity.class))).thenReturn(salvo);

        CursoEntity resultado = cursoService.criar(entrada);

        assertThat(resultado.getId()).isEqualTo(1);
        assertThat(resultado.getNome()).isEqualTo("Ciência da Computação");
    }

    @Test
    void deveLancarConflitoAoCriarCursoDuplicado() {
        CursoEntity entrada = CursoEntity.builder().nome("Sistemas").build();
        when(cursoRepository.existsByNomeIgnoreCase("Sistemas")).thenReturn(true);

        assertThatThrownBy(() -> cursoService.criar(entrada))
                .isInstanceOf(RecursoJaExisteException.class)
                .hasMessage("Curso de graduação já existente.");
    }

    @Test
    void deveLancarNaoEncontradoAoBuscarCursoInexistente() {
        when(cursoRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cursoService.buscarPorId(99))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Curso de graduação não encontrado.");
    }

    @Test
    void deveListarCursosComESemFiltro() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<CursoEntity> page = new PageImpl<>(List.of(CursoEntity.builder().id(1).nome("ADS").build()));

        when(cursoRepository.listarAtivos(pageable)).thenReturn(page);
        when(cursoRepository.listarAtivosPorNome("ads", pageable)).thenReturn(page);

        assertThat(cursoService.listar(null, pageable).getContent()).hasSize(1);
        assertThat(cursoService.listar(" ads ", pageable).getContent()).hasSize(1);
    }

    @Test
    void deveAtualizarCurso() {
        CursoEntity existente = CursoEntity.builder().id(1).nome("ADS").build();
        CursoEntity novosDados = CursoEntity.builder().nome("  Engenharia de Software ").build();

        when(cursoRepository.findById(1)).thenReturn(Optional.of(existente));
        when(cursoRepository.existsByNomeIgnoreCaseAndIdNot("Engenharia de Software", 1)).thenReturn(false);
        when(cursoRepository.save(existente)).thenReturn(existente);

        assertThat(cursoService.atualizar(1, novosDados).getNome()).isEqualTo("Engenharia de Software");
    }

    @Test
    void deveLancarConflitoAoAtualizarCursoDuplicado() {
        CursoEntity existente = CursoEntity.builder().id(1).nome("ADS").build();
        CursoEntity novosDados = CursoEntity.builder().nome("Sistemas").build();

        when(cursoRepository.findById(1)).thenReturn(Optional.of(existente));
        when(cursoRepository.existsByNomeIgnoreCaseAndIdNot("Sistemas", 1)).thenReturn(true);

        assertThatThrownBy(() -> cursoService.atualizar(1, novosDados))
                .isInstanceOf(RecursoJaExisteException.class)
                .hasMessage("Curso de graduação já existente.");
    }

    @Test
    void deveExcluirCurso() {
        CursoEntity existente = CursoEntity.builder().id(1).nome("ADS").build();
        when(cursoRepository.findById(1)).thenReturn(Optional.of(existente));

        cursoService.excluir(1);

        verify(cursoRepository).delete(existente);
    }
}
