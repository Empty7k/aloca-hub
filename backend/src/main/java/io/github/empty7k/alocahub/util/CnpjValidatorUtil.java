package io.github.empty7k.alocahub.util;

public final class CnpjValidatorUtil {

    private static final int[] PESOS_PRIMEIRO_DIGITO = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_SEGUNDO_DIGITO = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private CnpjValidatorUtil() {
    }

    public static String sanitizar(String cnpj) {
        if (cnpj == null) {
            return "";
        }
        return cnpj.replaceAll("\\D", "");
    }

    public static boolean isValid(String cnpj) {
        String digitos = sanitizar(cnpj);
        if (digitos.length() != 14) {
            return false;
        }
        if (digitos.chars().distinct().count() == 1) {
            return false;
        }

        int dv1 = calcularDigito(digitos, PESOS_PRIMEIRO_DIGITO);
        int dv2 = calcularDigito(digitos, PESOS_SEGUNDO_DIGITO);
        return (digitos.charAt(12) - '0') == dv1 && (digitos.charAt(13) - '0') == dv2;
    }

    private static int calcularDigito(String digitos, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += (digitos.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
