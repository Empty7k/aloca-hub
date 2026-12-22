package io.github.empty7k.alocahub.enums;

import java.util.Locale;

public enum UfBrasil {
    AC, AL, AP, AM, BA, CE, DF, ES, GO,
    MA, MT, MS, MG, PA, PB, PR, PE, PI,
    RJ, RN, RS, RO, RR, SC, SP, SE, TO;

    public static boolean isValid(String uf) {
        if (uf == null || uf.isBlank()) {
            return false;
        }
        try {
            UfBrasil.valueOf(uf.strip().toUpperCase(Locale.ROOT));
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
