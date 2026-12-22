package io.github.empty7k.alocahub.util;

import java.util.ArrayList;
import java.util.List;

public final class CsvParserUtil {

    private static final char BOM = '\uFEFF';

    private CsvParserUtil() {
    }

    public static String removerBom(String linha) {
        if (linha != null && !linha.isEmpty() && linha.charAt(0) == BOM) {
            return linha.substring(1);
        }
        return linha;
    }

    public static char detectarDelimitador(String cabecalho) {
        if (cabecalho == null) {
            return ',';
        }
        int virgulas = 0;
        int pontoEVirgula = 0;
        boolean entreAspas = false;
        for (int i = 0; i < cabecalho.length(); i++) {
            char c = cabecalho.charAt(i);
            if (c == '"') {
                entreAspas = !entreAspas;
            } else if (!entreAspas) {
                if (c == ',') {
                    virgulas++;
                } else if (c == ';') {
                    pontoEVirgula++;
                }
            }
        }
        return pontoEVirgula > virgulas ? ';' : ',';
    }

    public static List<String> parseLinha(String linha, char delimitador) {
        List<String> campos = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        boolean entreAspas = false;

        for (int i = 0; i < linha.length(); i++) {
            char c = linha.charAt(i);
            if (c == '"') {
                if (entreAspas && i + 1 < linha.length() && linha.charAt(i + 1) == '"') {
                    atual.append('"');
                    i++;
                } else {
                    entreAspas = !entreAspas;
                }
            } else if (c == delimitador && !entreAspas) {
                campos.add(atual.toString());
                atual.setLength(0);
            } else {
                atual.append(c);
            }
        }
        campos.add(atual.toString());
        return campos;
    }

    public static String sanitizarNomeArquivo(String nomeOriginal) {
        if (nomeOriginal == null || nomeOriginal.isBlank()) {
            return "importacao.csv";
        }
        String semDiretorio = nomeOriginal.replace('\\', '/');
        int ultimaBarra = semDiretorio.lastIndexOf('/');
        String basename = ultimaBarra >= 0 ? semDiretorio.substring(ultimaBarra + 1) : semDiretorio;
        basename = basename.strip();
        if (basename.isEmpty()) {
            return "importacao.csv";
        }
        return basename.length() > 255 ? basename.substring(basename.length() - 255) : basename;
    }

    public static boolean possuiPrefixoFormula(String valor) {
        if (valor == null || valor.isEmpty()) {
            return false;
        }
        char primeiro = valor.charAt(0);
        return primeiro == '=' || primeiro == '+' || primeiro == '@';
    }
}
