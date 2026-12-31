package com.saudefacil.core.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class CpfValidatorTest {

    @ParameterizedTest
    @ValueSource(strings = {"52998224725", "529.982.247-25", "11144477735", "98765432100", "12345678909"})
    void validCheckDigits_areAccepted(String cpf) {
        assertThat(CpfValidator.isValid(cpf)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345678901", "123.456.789-01", "12345678900", "30000000001", "11111111111",
            "00000000000", "1234567890", "123456789012", "abcdefghijk", ""})
    void invalidCheckDigitsOrShape_areRejected(String cpf) {
        assertThat(CpfValidator.isValid(cpf)).isFalse();
    }

    @Test
    void nullIsRejected() {
        assertThat(CpfValidator.isValid(null)).isFalse();
    }
}
