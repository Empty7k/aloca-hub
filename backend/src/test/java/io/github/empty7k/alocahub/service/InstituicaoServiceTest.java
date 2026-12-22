package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.InstituicaoEntity;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.repository.InstituicaoRepository;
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
class InstituicaoServiceTest {

    @Mock
    private InstituicaoRepository instituicaoRepository;

    @InjectMocks
    private InstituicaoService instituicaoService;

    @Test
    void deveCriarInstituicaoNormalizandoDados() {
        InstituicaoEntity entrada = InstituicaoEntity.builder()
                .nome("  USP  ")
                .cidade("  São Paulo ")
                .uf(" sp ")
                .build();
        InstituicaoEntity salva = InstituicaoEntity.builder()
                .id(1).nome("USP").cidade("São Paulo").uf("SP").build();

        when(instituicaoRepository.existsByNomeIgnoreCaseAndCidadeIgnoreCaseAndUfIgnoreCase("USP", "São Paulo", "SP"))
                .thenReturn(false);
        when(instituicaoRepository.save(any(InstituicaoEntity.class))).thenReturn(salva);

        InstituicaoEntity resultado = instituicaoService.criar(entrada);

        assertThat(resultado.getId()).isEqualTo(1);
        assertThat(resultado.getUf()).isEqualTo("SP");
        assertThat(entrada.getNome()).isEqualTo("USP");
        assertThat(entrada.getCidade()).isEqualTo("São Paulo");
    }

    @Test
    void deveLancarConflitoAoCriarInstituicaoDuplicada() {
        InstituicaoEntity entrada = InstituicaoEntity.builder()
                .nome("USP").cidade("São Paulo").uf("SP").build();

        when(instituicaoRepository.existsByNomeIgnoreCaseAndCidadeIgnoreCaseAndUfIgnoreCase("USP", "São Paulo", "SP"))
                .thenReturn(true);

        assertThatThrownBy(() -> instituicaoService.criar(entrada))
                .isInstanceOf(RecursoJaExisteException.class)
                .hasMessage("Instituição de ensino já existente.");
    }

    @Test
    void deveLancarNaoEncontradoAoBuscarInstituicaoInexistente() {
        when(instituicaoRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> instituicaoService.buscarPorId(99))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Instituição de ensino não encontrada.");
    }

    @Test
    void deveListarInstituicoesComESemFiltro() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<InstituicaoEntity> page = new PageImpl<>(List.of(
                InstituicaoEntity.builder().id(1).nome("USP").cidade("São Paulo").uf("SP").build()
        ));

        when(instituicaoRepository.listarAtivos(pageable)).thenReturn(page);
        when(instituicaoRepository.listarAtivosPorNome("usp", pageable)).thenReturn(page);

        assertThat(instituicaoService.listar(null, pageable).getContent()).hasSize(1);
        assertThat(instituicaoService.listar(" usp ", pageable).getContent()).hasSize(1);
    }

    @Test
    void deveAtualizarInstituicao() {
        InstituicaoEntity existente = InstituicaoEntity.builder()
                .id(1).nome("USP").cidade("São Paulo").uf("SP").build();
        InstituicaoEntity novosDados = InstituicaoEntity.builder()
                .nome("  UNICAMP ").cidade(" Campinas ").uf("sp").build();

        when(instituicaoRepository.findById(1)).thenReturn(Optional.of(existente));
        when(instituicaoRepository.existsByNomeIgnoreCaseAndCidadeIgnoreCaseAndUfIgnoreCaseAndIdNot(
                "UNICAMP", "Campinas", "SP", 1)).thenReturn(false);
        when(instituicaoRepository.save(existente)).thenReturn(existente);

        InstituicaoEntity atualizada = instituicaoService.atualizar(1, novosDados);

        assertThat(atualizada.getNome()).isEqualTo("UNICAMP");
        assertThat(atualizada.getCidade()).isEqualTo("Campinas");
        assertThat(atualizada.getUf()).isEqualTo("SP");
    }

    @Test
    void deveLancarConflitoAoAtualizarInstituicaoDuplicada() {
        InstituicaoEntity existente = InstituicaoEntity.builder()
                .id(1).nome("USP").cidade("São Paulo").uf("SP").build();
        InstituicaoEntity novosDados = InstituicaoEntity.builder()
                .nome("UNICAMP").cidade("Campinas").uf("SP").build();

        when(instituicaoRepository.findById(1)).thenReturn(Optional.of(existente));
        when(instituicaoRepository.existsByNomeIgnoreCaseAndCidadeIgnoreCaseAndUfIgnoreCaseAndIdNot(
                "UNICAMP", "Campinas", "SP", 1)).thenReturn(true);

        assertThatThrownBy(() -> instituicaoService.atualizar(1, novosDados))
                .isInstanceOf(RecursoJaExisteException.class)
                .hasMessage("Instituição de ensino já existente.");
    }

    @Test
    void deveExcluirInstituicao() {
        InstituicaoEntity existente = InstituicaoEntity.builder()
                .id(1).nome("USP").cidade("São Paulo").uf("SP").build();
        when(instituicaoRepository.findById(1)).thenReturn(Optional.of(existente));

        instituicaoService.excluir(1);

        verify(instituicaoRepository).delete(existente);
    }
}
