package com.saudefacil.application.service.magiclink;

import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.MagicLinkToken;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.EmailPort;
import com.saudefacil.domain.port.out.auth.MagicLinkTokenRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RequestMagicLinkServiceTest {

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private MagicLinkTokenRepositoryPort tokenRepository;

    @Mock
    private EmailPort emailPort;

    private RequestMagicLinkService service;
    private User testUser;

    @BeforeEach
    void setUp() {
        service = new RequestMagicLinkService(userRepository, tokenRepository, emailPort);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "appUrl", "http://localhost:3000");

        testUser = User.builder()
                .id("user-123")
                .email("test@example.com")
                .name("Test User")
                .build();
    }

    @Test
    void execute_sendsEmailWithMagicLink_whenValidEmail() {
        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(testUser));
        when(tokenRepository.countByUserIdAndCreatedAtAfter(eq("user-123"), any(LocalDateTime.class)))
                .thenReturn(0L);

        service.execute("test@example.com");

        ArgumentCaptor<MagicLinkToken> tokenCaptor = ArgumentCaptor.forClass(MagicLinkToken.class);
        verify(tokenRepository).save(tokenCaptor.capture());

        MagicLinkToken savedToken = tokenCaptor.getValue();
        assertThat(savedToken.getUser().getId()).isEqualTo("user-123");
        assertThat(savedToken.getToken()).isNotNull();
        assertThat(savedToken.getToken()).hasSize(32); // UUID without dashes

        verify(emailPort).sendMagicLink(
                "test@example.com",
                "Test User",
                "http://localhost:3000/auth/magic-link/verify?token=" + savedToken.getToken());
    }

    @Test
    void execute_silentlyReturns_whenEmailNotFound() {
        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        service.execute("unknown@example.com");

        verify(tokenRepository, never()).save(any());
        verify(emailPort, never()).sendMagicLink(anyString(), anyString(), anyString());
    }

    @Test
    void execute_throwsBadRequestException_whenTooManyRequestsInOneHour() {
        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(testUser));
        when(tokenRepository.countByUserIdAndCreatedAtAfter(eq("user-123"), any(LocalDateTime.class)))
                .thenReturn(3L); // MAX_REQUESTS_PER_HOUR = 3

        assertThatThrownBy(() -> service.execute("test@example.com"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Muitas tentativas");

        verify(tokenRepository, never()).save(any());
        verify(emailPort, never()).sendMagicLink(anyString(), anyString(), anyString());
    }

    @Test
    void execute_throwsBadRequestException_whenExactlyAtLimit() {
        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(testUser));
        when(tokenRepository.countByUserIdAndCreatedAtAfter(eq("user-123"), any(LocalDateTime.class)))
                .thenReturn(3L); // exactly at limit triggers exception

        assertThatThrownBy(() -> service.execute("test@example.com"))
                .isInstanceOf(BadRequestException.class);

        verify(tokenRepository, never()).save(any());
    }

    @Test
    void execute_deletePreviousTokens_beforeIssuingNew() {
        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(testUser));
        when(tokenRepository.countByUserIdAndCreatedAtAfter(eq("user-123"), any(LocalDateTime.class)))
                .thenReturn(0L);

        service.execute("test@example.com");

        verify(tokenRepository).deleteByUserId("user-123");
        verify(tokenRepository).save(any());
    }

    @Test
    void execute_tokenHasCorrectExpiry() {
        LocalDateTime beforeExecution = LocalDateTime.now();

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(testUser));
        when(tokenRepository.countByUserIdAndCreatedAtAfter(eq("user-123"), any(LocalDateTime.class)))
                .thenReturn(0L);

        service.execute("test@example.com");

        ArgumentCaptor<MagicLinkToken> tokenCaptor = ArgumentCaptor.forClass(MagicLinkToken.class);
        verify(tokenRepository).save(tokenCaptor.capture());

        MagicLinkToken savedToken = tokenCaptor.getValue();
        LocalDateTime afterExecution = LocalDateTime.now();

        // Should be approximately 15 minutes from now
        assertThat(savedToken.getExpiresAt())
                .isAfterOrEqualTo(beforeExecution.plusMinutes(15))
                .isBeforeOrEqualTo(afterExecution.plusMinutes(15).plusSeconds(1));
    }

    @Test
    void execute_allowsRequestWhenJustBelowLimit() {
        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(testUser));
        when(tokenRepository.countByUserIdAndCreatedAtAfter(eq("user-123"), any(LocalDateTime.class)))
                .thenReturn(2L); // Just below limit of 3

        service.execute("test@example.com");

        verify(tokenRepository).save(any());
        verify(emailPort).sendMagicLink(anyString(), anyString(), anyString());
    }

    @Test
    void execute_generatesValidUuidToken() {
        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(testUser));
        when(tokenRepository.countByUserIdAndCreatedAtAfter(eq("user-123"), any(LocalDateTime.class)))
                .thenReturn(0L);

        service.execute("test@example.com");

        ArgumentCaptor<MagicLinkToken> tokenCaptor = ArgumentCaptor.forClass(MagicLinkToken.class);
        verify(tokenRepository).save(tokenCaptor.capture());

        String token = tokenCaptor.getValue().getToken();
        // UUID format without dashes should be hex string of length 32
        assertThat(token)
                .matches("^[a-f0-9]{32}$")
                .doesNotContain("-");
    }

    @Test
    void execute_closedAccount_sendsNothing() {
        testUser.setDeletedAt(java.time.LocalDateTime.now());
        org.mockito.Mockito.when(userRepository.findByEmail("closed@example.com"))
                .thenReturn(java.util.Optional.of(testUser));

        service.execute("closed@example.com");

        org.mockito.Mockito.verifyNoInteractions(tokenRepository, emailPort);
    }
}
