package com.consultafacil.adapter.out.redis;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JwtBlacklistRedisAdapterTest {

    @Mock
    StringRedisTemplate stringRedisTemplate;

    @Mock
    ValueOperations<String, String> valueOperations;

    JwtBlacklistRedisAdapter adapter;

    @BeforeEach
    void setUp() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        adapter = new JwtBlacklistRedisAdapter(stringRedisTemplate);
    }

    @Test
    void blacklist_setsKeyWithSpecifiedTtl() {
        adapter.blacklist("token-abc", 3600L);

        verify(valueOperations).set(
                eq("jwt:blacklist:token-abc"),
                eq("1"),
                eq(Duration.ofSeconds(3600L)));
    }

    @Test
    void blacklist_ttlZero_usesMinimumOfOne() {
        adapter.blacklist("token-zero", 0L);

        verify(valueOperations).set(
                eq("jwt:blacklist:token-zero"),
                eq("1"),
                eq(Duration.ofSeconds(1L)));
    }

    @Test
    void blacklist_ttlNegative_usesMinimumOfOne() {
        adapter.blacklist("token-neg", -100L);

        verify(valueOperations).set(
                eq("jwt:blacklist:token-neg"),
                eq("1"),
                eq(Duration.ofSeconds(1L)));
    }

    @Test
    void blacklist_redisThrows_doesNotPropagate() {
        doThrow(new RuntimeException("Redis down"))
                .when(valueOperations).set(any(), any(), any(Duration.class));

        // should not throw
        adapter.blacklist("token-err", 3600L);
    }

    @Test
    void isBlacklisted_keyExists_returnsTrue() {
        when(stringRedisTemplate.hasKey("jwt:blacklist:token-exists")).thenReturn(Boolean.TRUE);

        assertThat(adapter.isBlacklisted("token-exists")).isTrue();
    }

    @Test
    void isBlacklisted_keyAbsent_returnsFalse() {
        when(stringRedisTemplate.hasKey("jwt:blacklist:token-absent")).thenReturn(Boolean.FALSE);

        assertThat(adapter.isBlacklisted("token-absent")).isFalse();
    }

    @Test
    void isBlacklisted_hasKeyReturnsNull_returnsFalse() {
        when(stringRedisTemplate.hasKey("jwt:blacklist:token-null")).thenReturn(null);

        assertThat(adapter.isBlacklisted("token-null")).isFalse();
    }

    @Test
    void isBlacklisted_redisThrows_failsOpenReturnsFalse() {
        doThrow(new RuntimeException("Redis connection refused"))
                .when(stringRedisTemplate).hasKey(any());

        assertThat(adapter.isBlacklisted("token-ex")).isFalse();
    }
}
