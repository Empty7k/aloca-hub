package io.github.empty7k.alocahub.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CnpjValidatorUtilTest {

    @Test
    void deveValidarCnpjValidoComESemMascara() {
        assertThat(CnpjValidatorUtil.isValid("11.222.333/0001-81")).isTrue();
        assertThat(CnpjValidatorUtil.isValid("11222333000181")).isTrue();
        assertThat(CnpjValidatorUtil.sanitizar("11.222.333/0001-81")).isEqualTo("11222333000181");
    }

    @Test
    void deveRejeitarCnpjsInvalidos() {
        assertThat(CnpjValidatorUtil.isValid(null)).isFalse();
        assertThat(CnpjValidatorUtil.isValid("")).isFalse();
        assertThat(CnpjValidatorUtil.isValid("11111111111111")).isFalse();
        assertThat(CnpjValidatorUtil.isValid("11.222.333/0001-82")).isFalse();
        assertThat(CnpjValidatorUtil.isValid("123456")).isFalse();
    }
}
