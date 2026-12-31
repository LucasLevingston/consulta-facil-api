package com.saudefacil.domain.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserHasWalkInCpfTest {

    private static User walkIn(String walkInCpf) {
        return User.builder().id("w-1").name("Pessoa").email("walkin-1@saudefacil.local")
                .walkInCpf(walkInCpf).build();
    }

    @Test
    void sameDigits_withOrWithoutMask_match() {
        assertThat(walkIn("52998224725").hasWalkInCpf("529.982.247-25")).isTrue();
    }

    @Test
    void differentCpf_doesNotMatch() {
        assertThat(walkIn("52998224725").hasWalkInCpf("11144477735")).isFalse();
    }

    @Test
    void recordWithoutWalkInCpf_neverMatches() {
        assertThat(walkIn(null).hasWalkInCpf(null)).isFalse();
        assertThat(walkIn(null).hasWalkInCpf("52998224725")).isFalse();
    }
}
