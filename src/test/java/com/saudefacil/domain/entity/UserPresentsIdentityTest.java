package com.saudefacil.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class UserPresentsIdentityTest {

    private static final LocalDate BIRTH = LocalDate.of(1990, 5, 20);

    private static User account(String cpf, LocalDate birthDate) {
        return User.builder().id("u-1").name("Maria").email("maria@email.com").cpf(cpf).birthDate(birthDate).build();
    }

    @Test
    void matchingCpfAndBirthDate_presentsIdentity() {
        assertThat(account("12345678901", BIRTH).presentsIdentity("12345678901", BIRTH)).isTrue();
    }

    @Test
    void formattedCpf_isComparedByDigits() {
        assertThat(account("12345678901", BIRTH).presentsIdentity("123.456.789-01", BIRTH)).isTrue();
    }

    @Test
    void wrongCpfOrBirthDate_doesNotPresentIdentity() {
        User user = account("12345678901", BIRTH);
        assertThat(user.presentsIdentity("99999999999", BIRTH)).isFalse();
        assertThat(user.presentsIdentity("12345678901", BIRTH.plusDays(1))).isFalse();
    }

    @Test
    void missingValues_neverMatch() {
        assertThat(account("12345678901", null).presentsIdentity("12345678901", null)).isFalse();
        assertThat(account(null, BIRTH).presentsIdentity(null, BIRTH)).isFalse();
        assertThat(account("12345678901", BIRTH).presentsIdentity(null, BIRTH)).isFalse();
        assertThat(account("12345678901", BIRTH).presentsIdentity("12345678901", null)).isFalse();
    }

    @Test
    void emptyStoredCpf_neverMatchesAnEmptyPresentedCpf() {
        assertThat(account("", BIRTH).presentsIdentity("", BIRTH)).isFalse();
    }
}
