package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.ImportacaoInstituicaoEntity;
import io.github.empty7k.alocahub.enums.StatusImportacao;
import io.github.empty7k.alocahub.repository.ErroImportacaoInstituicaoRepository;
import io.github.empty7k.alocahub.repository.ImportacaoInstituicaoRepository;
import io.github.empty7k.alocahub.repository.InstituicaoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImportacaoInstituicaoAsyncTest {

    @Mock
    private ImportacaoInstituicaoRepository importacaoRepository;
    @Mock
    private ErroImportacaoInstituicaoRepository erroRepository;
    @Mock
    private InstituicaoRepository instituicaoRepository;
    @Mock
    private ObjectProvider<ImportacaoInstituicaoAsyncProcessor> processorProvider;
    @Mock
    private ImportacaoInstituicaoAsyncProcessor processor;

    @Test
    void deveAgendarEProcessarAssincronamente() {
        byte[] csv = "nome,cidade,uf\nUSP,São Paulo,SP\n".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("arquivo", "lote.csv", "text/csv", csv);

        ImportacaoInstituicaoService service = new ImportacaoInstituicaoService(
                importacaoRepository, erroRepository, instituicaoRepository, processorProvider);
        when(processorProvider.getObject()).thenReturn(processor);
        when(importacaoRepository.save(any(ImportacaoInstituicaoEntity.class))).thenAnswer(inv -> {
            ImportacaoInstituicaoEntity entity = inv.getArgument(0);
            if (entity.getId() == null) {
                entity.setId(99);
            }
            return entity;
        });

        ImportacaoInstituicaoEntity agendada = service.agendarImportacaoAssincrona(file);
        assertThat(agendada.getStatus()).isEqualTo(StatusImportacao.PENDENTE);
        verify(processor).processarAsync(99, csv);

        ImportacaoInstituicaoEntity pendente = ImportacaoInstituicaoEntity.builder()
                .id(99).nomeArquivo("lote.csv").status(StatusImportacao.PENDENTE)
                .dataRecebimento(LocalDateTime.now()).totalLinhas(0).totalSucesso(0).totalErros(0).build();
        when(importacaoRepository.findById(99)).thenReturn(Optional.of(pendente));
        when(instituicaoRepository.existsByNomeIgnoreCaseAndCidadeIgnoreCaseAndUfIgnoreCase("USP", "São Paulo", "SP"))
                .thenReturn(false);

        ImportacaoInstituicaoAsyncProcessor realProcessor =
                new ImportacaoInstituicaoAsyncProcessor(importacaoRepository, service);
        realProcessor.processarAsync(99, csv);

        assertThat(pendente.getStatus()).isEqualTo(StatusImportacao.CONCLUIDA);
        assertThat(pendente.getTotalSucesso()).isEqualTo(1);
    }
}
