package com.saudefacil.application.service.passwordreset;

import com.saudefacil.domain.entity.PasswordResetToken;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.auth.PasswordResetTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.RefreshTokenRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResetPasswordServiceTest {

    @Mock PasswordResetTokenRepositoryPort tokenRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock RefreshTokenRepositoryPort refreshTokenRepository;

    @InjectMocks ResetPasswordService service;

    private User user;
    private PasswordResetToken validToken;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id("user-1")
                .email("joao@email.com")
                .name("João Silva")
                .password("old-hashed")
                .role(UserRole.PATIENT)
                .build();

        validToken = PasswordResetToken.builder()
                .id("token-1")
                .user(user)
                .token("valid-raw-token")
                .expiresAt(LocalDateTime.now().plusHours(1))
                .used(false)
                .build();

        lenient().when(tokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void reset_validToken_shouldEncodeAndSetNewPassword() {
        when(tokenRepository.findByToken("valid-raw-token")).thenReturn(Optional.of(validToken));
        when(passwordEncoder.encode("newPassword123")).thenReturn("new-hashed");

        service.execute("valid-raw-token", "newPassword123");

        assertThat(user.getPassword()).isEqualTo("new-hashed");
    }

    @Test
    void reset_validToken_shouldMarkTokenAsUsed() {
        when(tokenRepository.findByToken("valid-raw-token")).thenReturn(Optional.of(validToken));
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");

        service.execute("valid-raw-token", "newPassword123");

        assertThat(validToken.isUsed()).isTrue();
        verify(tokenRepository).save(validToken);
    }

    @Test
    void reset_invalidToken_shouldThrow400() {
        when(tokenRepository.findByToken("bad-token")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("bad-token", "newPassword"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Invalid reset token");
    }

    @Test
    void reset_alreadyUsedToken_shouldThrow400() {
        validToken.setUsed(true);
        when(tokenRepository.findByToken("valid-raw-token")).thenReturn(Optional.of(validToken));

        assertThatThrownBy(() -> service.execute("valid-raw-token", "newPassword"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Token has already been used");
    }

    @Test
    void reset_expiredToken_shouldThrow400() {
        var expiredToken = PasswordResetToken.builder()
                .user(user)
                .token("expired-token")
                .expiresAt(LocalDateTime.now().minusHours(1))
                .used(false)
                .build();
        when(tokenRepository.findByToken("expired-token")).thenReturn(Optional.of(expiredToken));

        assertThatThrownBy(() -> service.execute("expired-token", "newPassword"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Reset token has expired");
    }

    @Test
    void reset_validToken_shouldNotInteractWithEmailService() {
        when(tokenRepository.findByToken("valid-raw-token")).thenReturn(Optional.of(validToken));
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");

        service.execute("valid-raw-token", "newPassword123");

        verify(tokenRepository, times(1)).save(any());
        verifyNoMoreInteractions(tokenRepository);
    }

    @Test
    void reset_validToken_shouldRevokeRefreshTokensAndResetLockout() {
        user.recordFailedLogin(1, 15);
        when(tokenRepository.findByToken("valid-raw-token")).thenReturn(Optional.of(validToken));
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");

        service.execute("valid-raw-token", "newPassword123");

        verify(refreshTokenRepository).deleteByUserId("user-1");
        assertThat(user.getFailedLoginAttempts()).isZero();
        assertThat(user.isCurrentlyLocked()).isFalse();
    }

    @Test
    void reset_validToken_shouldRefuseAccessTokensIssuedBeforeTheReset() {
        when(tokenRepository.findByToken("valid-raw-token")).thenReturn(Optional.of(validToken));

        service.execute("valid-raw-token", "newPassword");

        assertThat(user.getTokensValidAfter()).isNotNull();
        assertThat(user.revokesTokenIssuedAt(java.util.Date.from(
                user.getTokensValidAfter().minusMinutes(1).atZone(java.time.ZoneId.systemDefault()).toInstant())))
                .isTrue();
    }

    @Test
    void execute_isTransactionalOnPublicEntryPoint() throws NoSuchMethodException {
        assertThat(ResetPasswordService.class.getMethod("execute", String.class, String.class)
                .isAnnotationPresent(Transactional.class)).isTrue();
    }

    @Test
    void execute_closedAccount_isRefused() {
        user.setDeletedAt(java.time.LocalDateTime.now());
        org.mockito.Mockito.when(tokenRepository.findByToken("closed"))
                .thenReturn(java.util.Optional.of(validToken));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.execute("closed", "NovaSenha@123"))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        org.mockito.Mockito.verifyNoInteractions(passwordEncoder);
    }
}
