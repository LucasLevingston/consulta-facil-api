package com.saudefacil.core.security;

import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.exception.RateLimitException;
import jakarta.servlet.DispatcherType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiRateLimitInterceptorTest {

    @Mock StringRedisTemplate redis;
    @Mock ValueOperations<String, String> values;

    private final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/ai/voice-booking");
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private AiRateLimitInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new AiRateLimitInterceptor(redis, 2);
        CustomUserDetails user = new CustomUserDetails(User.builder().id("u-1").build());
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(user, null));
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void withinTheLimit_passes() {
        when(redis.opsForValue()).thenReturn(values);
        when(values.increment("rate_limit:ai:u-1")).thenReturn(2L);

        assertThat(interceptor.preHandle(request, response, this)).isTrue();
    }

    @Test
    void keyRecreatedByTheIncrement_getsAnExpiry() {
        when(redis.opsForValue()).thenReturn(values);
        when(values.increment("rate_limit:ai:u-1")).thenReturn(1L);

        interceptor.preHandle(request, response, this);

        verify(redis).expire("rate_limit:ai:u-1", java.time.Duration.ofMinutes(1));
    }

    @Test
    void overTheLimit_isRefused() {
        when(redis.opsForValue()).thenReturn(values);
        when(values.increment("rate_limit:ai:u-1")).thenReturn(3L);

        assertThatThrownBy(() -> interceptor.preHandle(request, response, this))
                .isInstanceOf(RateLimitException.class);
    }

    @Test
    void redisUnavailable_passes() {
        when(redis.opsForValue()).thenThrow(new RuntimeException("down"));

        assertThat(interceptor.preHandle(request, response, this)).isTrue();
    }

    @Test
    void secondDispatchOfAStreamedReply_isNotCounted() {
        request.setDispatcherType(DispatcherType.ASYNC);

        assertThat(interceptor.preHandle(request, response, this)).isTrue();
        verifyNoInteractions(redis);
    }
}
