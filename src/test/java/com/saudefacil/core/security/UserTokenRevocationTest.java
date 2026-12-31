package com.saudefacil.core.security;

import com.saudefacil.domain.entity.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class UserTokenRevocationTest {

    private static Date at(LocalDateTime when) {
        return Date.from(when.atZone(ZoneId.systemDefault()).toInstant());
    }

    @Test
    void noRevocationPoint_acceptsEveryToken() {
        User user = User.builder().id("u-1").build();

        assertThat(user.revokesTokenIssuedAt(at(LocalDateTime.now().minusDays(30)))).isFalse();
        assertThat(user.revokesTokenIssuedAt(null)).isFalse();
    }

    @Test
    void tokenIssuedBeforeRevocation_isRefused() {
        LocalDateTime reset = LocalDateTime.of(2026, 12, 30, 12, 0, 0);
        User user = User.builder().id("u-1").tokensValidAfter(reset).build();

        assertThat(user.revokesTokenIssuedAt(at(reset.minusSeconds(5)))).isTrue();
    }

    @Test
    void tokenIssuedInTheSameSecondAsRevocation_isRefused() {
        LocalDateTime reset = LocalDateTime.of(2026, 12, 30, 12, 0, 0).plusNanos(400_000_000);
        User user = User.builder().id("u-1").tokensValidAfter(reset).build();

        assertThat(user.revokesTokenIssuedAt(at(reset.minusNanos(200_000_000)))).isTrue();
    }

    @Test
    void tokenIssuedAfterRevocation_isAccepted() {
        LocalDateTime reset = LocalDateTime.of(2026, 12, 30, 12, 0, 0);
        User user = User.builder().id("u-1").tokensValidAfter(reset).build();

        assertThat(user.revokesTokenIssuedAt(at(reset.plusSeconds(2)))).isFalse();
    }

    @Test
    void tokenWithoutIssueTime_isRefusedOnceRevocationExists() {
        User user = User.builder().id("u-1").tokensValidAfter(LocalDateTime.now()).build();

        assertThat(user.revokesTokenIssuedAt(null)).isTrue();
    }
}
