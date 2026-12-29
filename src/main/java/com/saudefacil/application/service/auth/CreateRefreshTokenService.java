package com.saudefacil.application.service.auth;

import com.saudefacil.core.exception.UnauthorizedException;
import com.saudefacil.domain.entity.RefreshToken;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.auth.RefreshTokenRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CreateRefreshTokenService {

    private static final int REFRESH_TOKEN_TTL_DAYS = 30;

    private final RefreshTokenRepositoryPort refreshTokenRepository;

    public RefreshToken createFor(User user) {
        // Every way of signing in ends here: a closed account keeps its e-mail but never gets a session.
        if (user.getDeletedAt() != null) {
            throw new UnauthorizedException("Conta encerrada.");
        }
        String rawToken = UUID.randomUUID().toString().replace("-", "");
        return refreshTokenRepository.save(RefreshToken.builder()
                .token(rawToken)
                .user(user)
                .expiresAt(LocalDateTime.now().plusDays(REFRESH_TOKEN_TTL_DAYS))
                .build());
    }
}
