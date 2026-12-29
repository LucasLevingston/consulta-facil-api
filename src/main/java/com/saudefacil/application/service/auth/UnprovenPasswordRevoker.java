package com.saudefacil.application.service.auth;

import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.auth.MagicLinkTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.PasswordResetTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.RefreshTokenRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Called when a verified Google identity is about to be linked to an existing account found by e-mail.
 * A password set at sign-up is not proof of e-mail ownership, so when the account has never proven its
 * e-mail (no used password-reset or magic-link token), the password is removed and the sessions issued
 * so far are revoked. An account that has proven its e-mail is left untouched.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UnprovenPasswordRevoker {

    private final PasswordResetTokenRepositoryPort passwordResetTokenRepository;
    private final MagicLinkTokenRepositoryPort magicLinkTokenRepository;
    private final RefreshTokenRepositoryPort refreshTokenRepository;

    /** Changes the user in memory; the caller saves it. */
    public void revokeIfEmailUnproven(User user) {
        if (user.getPassword() == null) {
            return;
        }
        if (passwordResetTokenRepository.existsUsedByUserId(user.getId())
                || magicLinkTokenRepository.existsUsedByUserId(user.getId())) {
            return;
        }
        user.setPassword(null);
        refreshTokenRepository.deleteByUserId(user.getId());
        log.info("[GoogleOAuth] Password and sessions revoked on link, e-mail never proven userId={}", user.getId());
    }
}
