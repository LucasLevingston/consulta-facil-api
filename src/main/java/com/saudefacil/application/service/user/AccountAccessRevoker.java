package com.saudefacil.application.service.user;

import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.auth.MagicLinkTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.PasswordResetTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.RefreshTokenRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Ends the access of a closed account and takes its professional profile off search. Records are
 * kept: documents, files, insurance, conversations, address, contacts and clinical data.
 */
@Component
@RequiredArgsConstructor
public class AccountAccessRevoker {

    private final RefreshTokenRepositoryPort refreshTokens;
    private final PasswordResetTokenRepositoryPort passwordResetTokens;
    private final MagicLinkTokenRepositoryPort magicLinkTokens;

    public void revoke(User user) {
        refreshTokens.deleteByUserId(user.getId());
        passwordResetTokens.deleteByUserId(user.getId());
        magicLinkTokens.deleteByUserId(user.getId());
        if (user.getProfessionalProfile() != null) {
            user.getProfessionalProfile().withdrawFromSearch();
        }
    }
}
