package com.saudefacil.core.security;

import com.saudefacil.domain.exception.RateLimitException;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;

/** Caps the calls each user can make per minute to the routes that are billed by the AI provider. */
@Slf4j
@Component
public class AiRateLimitInterceptor implements HandlerInterceptor {

    private static final String KEY_PREFIX = "rate_limit:ai:";
    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final StringRedisTemplate redis;
    private final int requestsPerMinute;

    public AiRateLimitInterceptor(StringRedisTemplate redis,
                                  @Value("${ai.rate-limit.requests-per-minute:20}") int requestsPerMinute) {
        this.redis = redis;
        this.requestsPerMinute = requestsPerMinute;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // A streamed reply is dispatched a second time; only the original request counts.
        if (request.getDispatcherType() != DispatcherType.REQUEST) {
            return true;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails user
                && countInWindow(user.getUserId()) > requestsPerMinute) {
            throw new RateLimitException("AI_RATE_LIMIT", "Muitas solicitações ao assistente. Aguarde um minuto.");
        }
        return true;
    }

    private long countInWindow(String userId) {
        String key = KEY_PREFIX + userId;
        try {
            redis.opsForValue().setIfAbsent(key, "0", WINDOW);
            Long count = redis.opsForValue().increment(key);
            // The key may expire between the two calls above; the increment then recreates it without a TTL.
            if (count != null && count == 1) {
                redis.expire(key, WINDOW);
            }
            return count == null ? 0 : count;
        } catch (Exception e) {
            // Fail open, as the authentication rate limit does.
            log.warn("AI rate limit unavailable: {}", e.getMessage());
            return 0;
        }
    }
}
