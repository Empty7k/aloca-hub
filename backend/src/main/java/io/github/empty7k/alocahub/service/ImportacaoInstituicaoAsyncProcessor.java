package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.ImportacaoInstituicaoEntity;
import io.github.empty7k.alocahub.enums.StatusImportacao;
import io.github.empty7k.alocahub.repository.ImportacaoInstituicaoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImportacaoInstituicaoAsyncProcessor {

    private final ImportacaoInstituicaoRepository importacaoRepository;
    private final ImportacaoInstituicaoService importacaoService;

    @Async("csvImportExecutor")
    @Transactional
    public void processarAsync(Integer importacaoId, byte[] conteudoCsv) {
        ImportacaoInstituicaoEntity importacao = importacaoRepository.findById(importacaoId).orElse(null);
        if (importacao == null) {
            log.warn("Importação assíncrona não encontrada para processamento: importacaoId={}", importacaoId);
            return;
        }

        LocalDateTime inicio = LocalDateTime.now();
        if (inicio.isBefore(importacao.getDataRecebimento())) {
            inicio = importacao.getDataRecebimento();
        }
        importacao.setStatus(StatusImportacao.PROCESSANDO);
        importacao.setDataInicio(inicio);
        importacao = importacaoRepository.save(importacao);

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ByteArrayInputStream(conteudoCsv), StandardCharsets.UTF_8))) {
            importacaoService.processarConteudo(importacao, reader);
        } catch (IOException | RuntimeException ex) {
            LocalDateTime fim = LocalDateTime.now();
            if (fim.isBefore(importacao.getDataInicio())) {
                fim = importacao.getDataInicio();
            }
            importacao.setStatus(StatusImportacao.FALHA);
            importacao.setDataFim(fim);
            importacaoRepository.save(importacao);
            log.error("Falha na importação assíncrona de instituições: importacaoId={}", importacaoId, ex);
        }
    }
}
