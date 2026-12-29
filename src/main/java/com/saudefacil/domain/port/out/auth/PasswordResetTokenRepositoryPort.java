package com.saudefacil.domain.port.out.auth;

import com.saudefacil.domain.entity.PasswordResetToken;

import java.util.Optional;

public interface PasswordResetTokenRepositoryPort {

    PasswordResetToken save(PasswordResetToken token);

    Optional<PasswordResetToken> findByToken(String token);

    void deleteByUserId(String userId);

    boolean existsUsedByUserId(String userId);
}
