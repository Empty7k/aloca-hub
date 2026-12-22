package io.github.empty7k.alocahub.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CsvParserUtilTest {

    @Test
    void deveRemoverBomQuandoPresente() {
        assertThat(CsvParserUtil.removerBom("\uFEFFnome,cidade,uf")).isEqualTo("nome,cidade,uf");
        assertThat(CsvParserUtil.removerBom("nome,cidade,uf")).isEqualTo("nome,cidade,uf");
        assertThat(CsvParserUtil.removerBom(null)).isNull();
    }

    @Test
    void deveDetectarDelimitador() {
        assertThat(CsvParserUtil.detectarDelimitador("nome,cidade,uf")).isEqualTo(',');
        assertThat(CsvParserUtil.detectarDelimitador("nome;cidade;uf")).isEqualTo(';');
        assertThat(CsvParserUtil.detectarDelimitador("\"a;b;c\",d,e")).isEqualTo(',');
    }

    @Test
    void deveFazerParseDeLinhaComAspasEDelimitadorInterno() {
        List<String> campos = CsvParserUtil.parseLinha("\"Faculdade, Teste \"\"A\"\"\",São Paulo,SP", ',');
        assertThat(campos).containsExactly("Faculdade, Teste \"A\"", "São Paulo", "SP");
    }

    @Test
    void deveSanitizarNomeArquivo() {
        assertThat(CsvParserUtil.sanitizarNomeArquivo("C:\\temp\\instituicoes.csv")).isEqualTo("instituicoes.csv");
        assertThat(CsvParserUtil.sanitizarNomeArquivo("../../etc/dados.csv")).isEqualTo("dados.csv");
        assertThat(CsvParserUtil.sanitizarNomeArquivo("  ")).isEqualTo("importacao.csv");
        assertThat(CsvParserUtil.sanitizarNomeArquivo(null)).isEqualTo("importacao.csv");
        String muitoLongo = "a".repeat(300) + ".csv";
        String sanitizado = CsvParserUtil.sanitizarNomeArquivo(muitoLongo);
        assertThat(sanitizado).hasSize(255).endsWith(".csv");
    }

    @Test
    void deveDetectarPrefixoFormula() {
        assertThat(CsvParserUtil.possuiPrefixoFormula("=SUM(A1)")).isTrue();
        assertThat(CsvParserUtil.possuiPrefixoFormula("+1+1")).isTrue();
        assertThat(CsvParserUtil.possuiPrefixoFormula("@cmd")).isTrue();
        assertThat(CsvParserUtil.possuiPrefixoFormula("USP")).isFalse();
        assertThat(CsvParserUtil.possuiPrefixoFormula("")).isFalse();
        assertThat(CsvParserUtil.possuiPrefixoFormula(null)).isFalse();
    }
}
