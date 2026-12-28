package com.consultafacil.core.security;

import io.github.bucket4j.distributed.BucketProxy;
import io.github.bucket4j.distributed.proxy.RemoteBucketBuilder;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthRateLimitFilterMagicLinkTest {

    @Mock LettuceConnectionFactory lettuceConnectionFactory;
    @Mock FilterChain chain;
    @Mock LettuceBasedProxyManager<String> proxyManager;
    @Mock RemoteBucketBuilder<String> builder;
    @Mock BucketProxy bucket;

    @Test
    @SuppressWarnings("unchecked")
    void magicLinkRequests_areLimitedPerAddress() throws Exception {
        when(lettuceConnectionFactory.getNativeClient()).thenThrow(new RuntimeException("no redis"));
        AuthRateLimitFilter filter = new AuthRateLimitFilter(5, 3, lettuceConnectionFactory);
        ReflectionTestUtils.setField(filter, "forgotProxyManager", proxyManager);
        when(proxyManager.builder()).thenReturn(builder);
        when(builder.build(eq("rate_limit:magic:10.0.0.9"), any(Supplier.class))).thenReturn(bucket);
        when(bucket.tryConsume(1)).thenReturn(false);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v1/auth/magic-link");
        request.setRemoteAddr("10.0.0.9");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(429);
        verifyNoInteractions(chain);
    }
}
