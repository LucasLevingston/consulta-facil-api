package com.saudefacil.domain.port.out.auth;

import com.saudefacil.domain.entity.MagicLinkToken;

import java.time.LocalDateTime;
import java.util.Optional;

public interface MagicLinkTokenRepositoryPort {

    MagicLinkToken save(MagicLinkToken token);

    Optional<MagicLinkToken> findByToken(String token);

    void deleteByUserId(String userId);

    boolean existsUsedByUserId(String userId);

    long countByUserIdAndCreatedAtAfter(String userId, LocalDateTime since);
}
