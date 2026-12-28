package com.consultafacil.application.service.auth;

import com.consultafacil.core.security.JwtTokenProvider;
import com.consultafacil.domain.entity.RefreshToken;
import com.consultafacil.domain.port.out.auth.JwtBlacklistPort;
import com.consultafacil.domain.port.out.auth.RefreshTokenRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogoutServiceTest {

    @Mock
    JwtBlacklistPort jwtBlacklistPort;

    @Mock
    JwtTokenProvider jwtTokenProvider;

    @Mock
    RefreshTokenRepositoryPort refreshTokenRepository;

    @InjectMocks
    LogoutService logoutService;

    @Test
    void execute_validBearerToken_blacklistsTokenWithCorrectTtl() {
        String rawToken = "eyJhbGciOiJIUzUxMiJ9.valid.token";
        String bearerToken = "Bearer " + rawToken;
        long futureMs = System.currentTimeMillis() + 3600_000L;
        when(jwtTokenProvider.getExpiration(rawToken)).thenReturn(Optional.of(new Date(futureMs)));

        logoutService.execute(bearerToken, null);

        verify(jwtBlacklistPort).blacklist(eq(rawToken), longThat(ttl -> ttl > 3590L && ttl <= 3600L));
    }

    @Test
    void execute_tokenWithoutBearerPrefix_blacklistsAsIs() {
        String rawToken = "plain.token.value";
        long futureMs = System.currentTimeMillis() + 60_000L;
        when(jwtTokenProvider.getExpiration(rawToken)).thenReturn(Optional.of(new Date(futureMs)));

        logoutService.execute(rawToken, null);

        verify(jwtBlacklistPort).blacklist(eq(rawToken), longThat(ttl -> ttl >= 1L));
    }

    @Test
    void execute_expiredToken_blacklistsWithMinimumTtlOfOne() {
        String rawToken = "expired.token";
        long pastMs = System.currentTimeMillis() - 10_000L;
        when(jwtTokenProvider.getExpiration(rawToken)).thenReturn(Optional.of(new Date(pastMs)));

        logoutService.execute(rawToken, null);

        verify(jwtBlacklistPort).blacklist(eq(rawToken), eq(1L));
    }

    @Test
    void execute_unparseableToken_blacklistsWithFallbackTtl() {
        String rawToken = "unparseable";
        when(jwtTokenProvider.getExpiration(rawToken)).thenReturn(Optional.empty());

        logoutService.execute(rawToken, null);

        verify(jwtBlacklistPort).blacklist(eq(rawToken), eq(1L));
    }

    @Test
    void execute_nullToken_doesNotThrow() {
        when(jwtTokenProvider.getExpiration(null)).thenReturn(Optional.empty());

        logoutService.execute(null, null);

        verify(jwtBlacklistPort).blacklist(eq(null), eq(1L));
    }

    @Test
    void execute_withoutRefreshToken_endsEveryRenewalOfTheUser() {
        when(jwtTokenProvider.getExpiration("access")).thenReturn(Optional.empty());
        when(jwtTokenProvider.validateToken("access")).thenReturn(true);
        when(jwtTokenProvider.getUserIdFromToken("access")).thenReturn("u-1");

        logoutService.execute("Bearer access", null);

        verify(refreshTokenRepository).deleteByUserId("u-1");
    }

    @Test
    void execute_withRefreshToken_revokesOnlyThatOne() {
        RefreshToken stored = RefreshToken.builder().token("renewal").build();
        when(jwtTokenProvider.getExpiration("access")).thenReturn(Optional.empty());
        when(refreshTokenRepository.findByToken("renewal")).thenReturn(Optional.of(stored));

        logoutService.execute("Bearer access", "renewal");

        assertThat(stored.isRevoked()).isTrue();
        verify(refreshTokenRepository).save(stored);
        verify(refreshTokenRepository, never()).deleteByUserId(org.mockito.ArgumentMatchers.anyString());
    }
}
