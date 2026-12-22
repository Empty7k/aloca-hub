package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.ErroImportacaoInstituicaoEntity;
import io.github.empty7k.alocahub.entity.ImportacaoInstituicaoEntity;
import io.github.empty7k.alocahub.entity.InstituicaoEntity;
import io.github.empty7k.alocahub.enums.StatusImportacao;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.repository.ErroImportacaoInstituicaoRepository;
import io.github.empty7k.alocahub.repository.ImportacaoInstituicaoRepository;
import io.github.empty7k.alocahub.repository.InstituicaoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImportacaoInstituicaoServiceTest {

    @Mock
    private ImportacaoInstituicaoRepository importacaoRepository;

    @Mock
    private ErroImportacaoInstituicaoRepository erroRepository;

    @Mock
    private InstituicaoRepository instituicaoRepository;

    @Mock
    private org.springframework.beans.factory.ObjectProvider<ImportacaoInstituicaoAsyncProcessor> asyncProcessorProvider;

    @InjectMocks
    private ImportacaoInstituicaoService service;

    @Test
    void deveImportarCsvComVirgulaBomEAspas() {
        String conteudo = "\uFEFFnome,cidade,uf\n"
                + "\"Universidade, Alpha\",São Paulo,sp\n"
                + "UNICAMP,Campinas,SP\n\n";
        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo", "instituicoes.csv", "text/csv", conteudo.getBytes(StandardCharsets.UTF_8));

        when(importacaoRepository.save(any(ImportacaoInstituicaoEntity.class))).thenAnswer(inv -> {
            ImportacaoInstituicaoEntity entity = inv.getArgument(0);
            if (entity.getId() == null) {
                entity.setId(10);
            }
            return entity;
        });
        when(instituicaoRepository.existsByNomeIgnoreCaseAndCidadeIgnoreCaseAndUfIgnoreCase(any(), any(), any()))
                .thenReturn(false);

        ImportacaoInstituicaoEntity resultado = service.importar(arquivo);

        assertThat(resultado.getId()).isEqualTo(10);
        assertThat(resultado.getStatus()).isEqualTo(StatusImportacao.CONCLUIDA);
        assertThat(resultado.getTotalLinhas()).isEqualTo(2);
        assertThat(resultado.getTotalSucesso()).isEqualTo(2);
        assertThat(resultado.getTotalErros()).isZero();
        verify(instituicaoRepository, times(2)).save(any(InstituicaoEntity.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void deveImportarCsvComPontoEVirgulaERegistrarErrosPorLinha() {
        String conteudo = "nome;cidade;uf\n"
                + "USP;São Paulo;SP\n"
                + "usp;são paulo;sp\n"
                + "UFV;Viçosa;ZZ\n"
                + "=CMD();Rio;RJ\n"
                + "FATEC;São Paulo;SP\n"
                + "SoDuasColunas;SP\n";
        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo", "lote.csv", "text/csv", conteudo.getBytes(StandardCharsets.UTF_8));

        when(importacaoRepository.save(any(ImportacaoInstituicaoEntity.class))).thenAnswer(inv -> {
            ImportacaoInstituicaoEntity entity = inv.getArgument(0);
            if (entity.getId() == null) {
                entity.setId(20);
            }
            return entity;
        });
        when(instituicaoRepository.existsByNomeIgnoreCaseAndCidadeIgnoreCaseAndUfIgnoreCase("USP", "São Paulo", "SP"))
                .thenReturn(false);
        when(instituicaoRepository.existsByNomeIgnoreCaseAndCidadeIgnoreCaseAndUfIgnoreCase("FATEC", "São Paulo", "SP"))
                .thenReturn(true);

        ImportacaoInstituicaoEntity resultado = service.importar(arquivo);

        assertThat(resultado.getStatus()).isEqualTo(StatusImportacao.CONCLUIDA);
        assertThat(resultado.getTotalLinhas()).isEqualTo(6);
        assertThat(resultado.getTotalSucesso()).isEqualTo(1);
        assertThat(resultado.getTotalErros()).isEqualTo(5);

        ArgumentCaptor<List<ErroImportacaoInstituicaoEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(erroRepository).saveAll(captor.capture());
        assertThat(captor.getValue())
                .extracting(ErroImportacaoInstituicaoEntity::getNumeroLinha)
                .containsExactly(3, 4, 5, 6, 7);
    }

    @Test
    void deveRejeitarArquivoVazioOuExtensaoInvalidaOuCabecalhoInvalido() {
        MockMultipartFile vazio = new MockMultipartFile("arquivo", "vazio.csv", "text/csv", new byte[0]);
        assertThatThrownBy(() -> service.importar(vazio))
                .isInstanceOf(RequisicaoInvalidaException.class);

        MockMultipartFile txt = new MockMultipartFile(
                "arquivo", "dados.txt", "text/plain", "nome,cidade,uf".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> service.importar(txt))
                .isInstanceOf(RequisicaoInvalidaException.class)
                .hasMessageContaining(".csv");

        MockMultipartFile cabecalhoRuim = new MockMultipartFile(
                "arquivo", "dados.csv", "text/csv", "a,b,c\n1,2,3".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> service.importar(cabecalhoRuim))
                .isInstanceOf(RequisicaoInvalidaException.class)
                .hasMessageContaining("Cabeçalho CSV inválido");
    }

    @Test
    void deveConsultarImportacaoEListarErros() {
        ImportacaoInstituicaoEntity importacao = ImportacaoInstituicaoEntity.builder()
                .id(5).nomeArquivo("a.csv").status(StatusImportacao.CONCLUIDA).build();
        PageRequest pageable = PageRequest.of(0, 10);
        Page<ErroImportacaoInstituicaoEntity> erros = new PageImpl<>(List.of(
                ErroImportacaoInstituicaoEntity.builder().id(1).importacao(importacao).numeroLinha(2).descricao("UF inválida").build()
        ));

        when(importacaoRepository.findById(5)).thenReturn(Optional.of(importacao));
        when(erroRepository.findByImportacaoIdOrderByNumeroLinhaAsc(5, pageable)).thenReturn(erros);

        assertThat(service.consultarPorId(5).getId()).isEqualTo(5);
        assertThat(service.listarErros(5, pageable).getContent()).hasSize(1);
    }

    @Test
    void deveLancar404QuandoImportacaoNaoExistir() {
        when(importacaoRepository.findById(404)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.consultarPorId(404))
                .isInstanceOf(RecursoNaoEncontradoException.class);

        assertThatThrownBy(() -> service.listarErros(404, PageRequest.of(0, 10)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
