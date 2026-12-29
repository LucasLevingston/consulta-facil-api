package com.saudefacil.application.service.auth;

import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.auth.MagicLinkTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.PasswordResetTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.RefreshTokenRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UnprovenPasswordRevokerTest {

    @Mock PasswordResetTokenRepositoryPort passwordResetTokenRepository;
    @Mock MagicLinkTokenRepositoryPort magicLinkTokenRepository;
    @Mock RefreshTokenRepositoryPort refreshTokenRepository;

    @InjectMocks UnprovenPasswordRevoker revoker;

    private User userWithPassword() {
        return User.builder().id("u-1").name("N").email("a@b.com").password("hash").build();
    }

    @Test
    void unprovenAccount_losesPasswordAndSessions() {
        User user = userWithPassword();

        revoker.revokeIfEmailUnproven(user);

        assertThat(user.getPassword()).isNull();
        verify(refreshTokenRepository).deleteByUserId("u-1");
    }

    @Test
    void accountWithUsedResetToken_isUntouched() {
        User user = userWithPassword();
        when(passwordResetTokenRepository.existsUsedByUserId("u-1")).thenReturn(true);

        revoker.revokeIfEmailUnproven(user);

        assertThat(user.getPassword()).isEqualTo("hash");
        verify(refreshTokenRepository, never()).deleteByUserId(any());
    }

    @Test
    void accountWithUsedMagicLink_isUntouched() {
        User user = userWithPassword();
        when(magicLinkTokenRepository.existsUsedByUserId("u-1")).thenReturn(true);

        revoker.revokeIfEmailUnproven(user);

        assertThat(user.getPassword()).isEqualTo("hash");
        verify(refreshTokenRepository, never()).deleteByUserId(any());
    }

    @Test
    void googleOnlyAccount_isNotChanged() {
        User user = User.builder().id("u-2").name("N").email("a@b.com").password(null).build();

        revoker.revokeIfEmailUnproven(user);

        verifyNoInteractions(refreshTokenRepository);
    }
}
