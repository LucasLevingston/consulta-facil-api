package com.saudefacil.core.seeder;

import com.github.javafaker.Faker;
import com.saudefacil.core.util.CpfValidator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CpfGeneratorUtilsTest {

    @Test
    void generateFakeCPF_alwaysProducesValidCheckDigits() {
        Faker faker = new Faker();

        for (int i = 0; i < 200; i++) {
            String cpf = CpfGeneratorUtils.generateFakeCPF(faker);

            assertThat(cpf).hasSize(11).matches("\\d{11}");
            assertThat(CpfValidator.isValid(cpf)).as(cpf).isTrue();
        }
    }
}
