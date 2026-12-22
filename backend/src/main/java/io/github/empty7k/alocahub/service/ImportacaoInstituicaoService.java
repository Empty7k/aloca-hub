package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.ErroImportacaoInstituicaoEntity;
import io.github.empty7k.alocahub.entity.ImportacaoInstituicaoEntity;
import io.github.empty7k.alocahub.entity.InstituicaoEntity;
import io.github.empty7k.alocahub.enums.StatusImportacao;
import io.github.empty7k.alocahub.enums.UfBrasil;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.repository.ErroImportacaoInstituicaoRepository;
import io.github.empty7k.alocahub.repository.ImportacaoInstituicaoRepository;
import io.github.empty7k.alocahub.repository.InstituicaoRepository;
import io.github.empty7k.alocahub.util.CsvParserUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ImportacaoInstituicaoService {

    private static final int MAX_NOME = 100;
    private static final int MAX_CIDADE = 50;

    private final ImportacaoInstituicaoRepository importacaoRepository;
    private final ErroImportacaoInstituicaoRepository erroRepository;
    private final InstituicaoRepository instituicaoRepository;
    private final ObjectProvider<ImportacaoInstituicaoAsyncProcessor> asyncProcessorProvider;

    public ImportacaoInstituicaoEntity importar(MultipartFile arquivo) {
        String nomeArquivo = validarArquivoCsv(arquivo);
        byte[] conteudo = lerBytes(arquivo);
        validarCabecalho(conteudo);

        LocalDateTime agora = LocalDateTime.now();
        ImportacaoInstituicaoEntity importacao = importacaoRepository.save(ImportacaoInstituicaoEntity.builder()
                .nomeArquivo(nomeArquivo)
                .status(StatusImportacao.PROCESSANDO)
                .dataRecebimento(agora)
                .dataInicio(agora)
                .totalLinhas(0)
                .totalSucesso(0)
                .totalErros(0)
                .build());

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ByteArrayInputStream(conteudo), StandardCharsets.UTF_8))) {
            return processarConteudo(importacao, reader);
        } catch (IOException ex) {
            LocalDateTime fim = LocalDateTime.now();
            if (fim.isBefore(importacao.getDataInicio())) {
                fim = importacao.getDataInicio();
            }
            importacao.setStatus(StatusImportacao.FALHA);
            importacao.setDataFim(fim);
            importacaoRepository.save(importacao);
            throw new RequisicaoInvalidaException("Não foi possível ler o arquivo CSV enviado.");
        }
    }

    public ImportacaoInstituicaoEntity agendarImportacaoAssincrona(MultipartFile arquivo) {
        String nomeArquivo = validarArquivoCsv(arquivo);
        byte[] conteudo = lerBytes(arquivo);
        validarCabecalho(conteudo);

        LocalDateTime agora = LocalDateTime.now();
        ImportacaoInstituicaoEntity importacao = importacaoRepository.save(ImportacaoInstituicaoEntity.builder()
                .nomeArquivo(nomeArquivo)
                .status(StatusImportacao.PENDENTE)
                .dataRecebimento(agora)
                .totalLinhas(0)
                .totalSucesso(0)
                .totalErros(0)
                .build());

        Integer importacaoId = importacao.getId();
        Runnable disparo = () -> asyncProcessorProvider.getObject().processarAsync(importacaoId, conteudo);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    disparo.run();
                }
            });
        } else {
            disparo.run();
        }

        return importacao;
    }

    ImportacaoInstituicaoEntity processarConteudo(
            ImportacaoInstituicaoEntity importacao,
            BufferedReader reader) throws IOException {
        String cabecalhoBruto = reader.readLine();
        if (cabecalhoBruto == null || cabecalhoBruto.isBlank()) {
            throw new RequisicaoInvalidaException("Cabeçalho CSV inválido. Esperado: nome,cidade,uf");
        }

        String cabecalho = CsvParserUtil.removerBom(cabecalhoBruto);
        char delimitador = CsvParserUtil.detectarDelimitador(cabecalho);
        List<String> colunasCabecalho = CsvParserUtil.parseLinha(cabecalho, delimitador);

        if (!cabecalhoValido(colunasCabecalho)) {
            throw new RequisicaoInvalidaException("Cabeçalho CSV inválido. Esperado: nome,cidade,uf");
        }

        List<ErroImportacaoInstituicaoEntity> erros = new ArrayList<>();
        Set<String> chavesProcessadas = new HashSet<>();
        int totalSucesso = 0;
        int totalErros = 0;
        int numeroLinha = 1;
        String linha;

        while ((linha = reader.readLine()) != null) {
            numeroLinha++;
            if (linha.isBlank()) {
                continue;
            }

            List<String> colunas = CsvParserUtil.parseLinha(linha, delimitador);
            String erroLinha = validarEExtrairErro(colunas, chavesProcessadas);

            if (erroLinha != null) {
                erros.add(ErroImportacaoInstituicaoEntity.builder()
                        .importacao(importacao)
                        .numeroLinha(numeroLinha)
                        .descricao(erroLinha)
                        .build());
                totalErros++;
                continue;
            }

            String nome = colunas.get(0).strip();
            String cidade = colunas.get(1).strip();
            String uf = colunas.get(2).strip().toUpperCase(Locale.ROOT);

            instituicaoRepository.save(InstituicaoEntity.builder()
                    .nome(nome)
                    .cidade(cidade)
                    .uf(uf)
                    .build());

            chavesProcessadas.add(gerarChave(nome, cidade, uf));
            totalSucesso++;
        }

        if (!erros.isEmpty()) {
            erroRepository.saveAll(erros);
        }

        LocalDateTime fim = LocalDateTime.now();
        if (fim.isBefore(importacao.getDataInicio())) {
            fim = importacao.getDataInicio();
        }

        importacao.setTotalLinhas(totalSucesso + totalErros);
        importacao.setTotalSucesso(totalSucesso);
        importacao.setTotalErros(totalErros);
        importacao.setStatus(StatusImportacao.CONCLUIDA);
        importacao.setDataFim(fim);

        ImportacaoInstituicaoEntity salva = importacaoRepository.save(importacao);
        log.info("Importação de instituições concluída: importacaoId={}, sucesso={}, erros={}",
                salva.getId(), totalSucesso, totalErros);
        return salva;
    }

    @Transactional(readOnly = true)
    public ImportacaoInstituicaoEntity consultarPorId(Integer id) {
        return importacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Importação de instituições não encontrada."));
    }

    @Transactional(readOnly = true)
    public Page<ErroImportacaoInstituicaoEntity> listarErros(Integer importacaoId, Pageable pageable) {
        consultarPorId(importacaoId);
        return erroRepository.findByImportacaoIdOrderByNumeroLinhaAsc(importacaoId, pageable);
    }

    private String validarArquivoCsv(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new RequisicaoInvalidaException("O arquivo CSV é obrigatório e não pode estar vazio.");
        }
        String nomeArquivo = CsvParserUtil.sanitizarNomeArquivo(arquivo.getOriginalFilename());
        if (!nomeArquivo.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new RequisicaoInvalidaException("Apenas arquivos com extensão .csv são permitidos.");
        }
        return nomeArquivo;
    }

    private byte[] lerBytes(MultipartFile arquivo) {
        try {
            return arquivo.getBytes();
        } catch (IOException ex) {
            throw new RequisicaoInvalidaException("Não foi possível ler o arquivo CSV enviado.");
        }
    }

    private void validarCabecalho(byte[] conteudo) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ByteArrayInputStream(conteudo), StandardCharsets.UTF_8))) {
            String cabecalhoBruto = reader.readLine();
            if (cabecalhoBruto == null || cabecalhoBruto.isBlank()) {
                throw new RequisicaoInvalidaException("Cabeçalho CSV inválido. Esperado: nome,cidade,uf");
            }
            String cabecalho = CsvParserUtil.removerBom(cabecalhoBruto);
            char delimitador = CsvParserUtil.detectarDelimitador(cabecalho);
            if (!cabecalhoValido(CsvParserUtil.parseLinha(cabecalho, delimitador))) {
                throw new RequisicaoInvalidaException("Cabeçalho CSV inválido. Esperado: nome,cidade,uf");
            }
        } catch (IOException ex) {
            throw new RequisicaoInvalidaException("Não foi possível ler o arquivo CSV enviado.");
        }
    }

    private boolean cabecalhoValido(List<String> colunas) {
        if (colunas.size() != 3) {
            return false;
        }
        return "nome".equalsIgnoreCase(colunas.get(0).strip())
                && "cidade".equalsIgnoreCase(colunas.get(1).strip())
                && "uf".equalsIgnoreCase(colunas.get(2).strip());
    }

    private String validarEExtrairErro(List<String> colunas, Set<String> chavesProcessadas) {
        if (colunas.size() != 3) {
            return "Quantidade de colunas inválida. Esperado: 3 colunas (nome, cidade, uf).";
        }

        String nome = colunas.get(0).strip();
        String cidade = colunas.get(1).strip();
        String uf = colunas.get(2).strip().toUpperCase(Locale.ROOT);

        if (nome.isEmpty()) {
            return "O nome da instituição é obrigatório.";
        }
        if (nome.length() > MAX_NOME) {
            return "O nome da instituição deve ter no máximo 100 caracteres.";
        }
        if (CsvParserUtil.possuiPrefixoFormula(nome)) {
            return "O nome da instituição contém prefixo não permitido.";
        }

        if (cidade.isEmpty()) {
            return "A cidade é obrigatória.";
        }
        if (cidade.length() > MAX_CIDADE) {
            return "A cidade deve ter no máximo 50 caracteres.";
        }
        if (CsvParserUtil.possuiPrefixoFormula(cidade)) {
            return "A cidade contém prefixo não permitido.";
        }

        if (!UfBrasil.isValid(uf)) {
            return "UF inválida. Informe uma sigla estadual brasileira válida.";
        }

        String chave = gerarChave(nome, cidade, uf);
        if (chavesProcessadas.contains(chave)) {
            return "Instituição duplicada no arquivo CSV.";
        }

        if (instituicaoRepository.existsByNomeIgnoreCaseAndCidadeIgnoreCaseAndUfIgnoreCase(nome, cidade, uf)) {
            return "Instituição já cadastrada.";
        }

        return null;
    }

    private String gerarChave(String nome, String cidade, String uf) {
        return nome.toLowerCase(Locale.ROOT) + "|"
                + cidade.toLowerCase(Locale.ROOT) + "|"
                + uf.toUpperCase(Locale.ROOT);
    }
}
