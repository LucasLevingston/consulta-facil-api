package com.saudefacil.adapter.out.persistence.auth;

import com.saudefacil.domain.entity.PasswordResetToken;
import com.saudefacil.domain.port.out.auth.PasswordResetTokenRepositoryPort;
import com.saudefacil.domain.repository.auth.PasswordResetTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PasswordResetTokenRepositoryAdapter implements PasswordResetTokenRepositoryPort {

    private final PasswordResetTokenRepository passwordResetTokenRepository;

    @Override
    public PasswordResetToken save(PasswordResetToken token) {
        return passwordResetTokenRepository.save(token);
    }

    @Override
    public Optional<PasswordResetToken> findByToken(String token) {
        return passwordResetTokenRepository.findByToken(token);
    }

    @Override
    public void deleteByUserId(String userId) {
        passwordResetTokenRepository.deleteByUserId(userId);
    }

    @Override
    public boolean existsUsedByUserId(String userId) {
        return passwordResetTokenRepository.existsByUserIdAndUsedTrue(userId);
    }
}
