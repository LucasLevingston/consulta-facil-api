package com.saudefacil.application.service.magiclink;

import com.saudefacil.core.util.EmailNormalizer;
import com.saudefacil.application.port.in.auth.RequestMagicLinkUseCase;
import com.saudefacil.core.util.PiiMask;
import com.saudefacil.domain.entity.MagicLinkToken;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.EmailPort;
import com.saudefacil.domain.port.out.auth.MagicLinkTokenRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RequestMagicLinkService implements RequestMagicLinkUseCase {

    private static final int MAX_REQUESTS_PER_HOUR = 3;
    private static final int TTL_MINUTES = 15;

    private final UserRepositoryPort userRepository;
    private final MagicLinkTokenRepositoryPort tokenRepository;
    private final EmailPort emailPort;

    @Value("${app.url:http://localhost:3000}")
    private String appUrl;

    @Override
    @Transactional
    public void execute(String email) {
        Optional<User> userOpt = userRepository.findByEmail(EmailNormalizer.normalize(email))
                .filter(u -> u.getDeletedAt() == null);
        if (userOpt.isEmpty()) {
            // don't reveal whether email exists
            log.debug("[MagicLink] Requested for unknown email: {}", PiiMask.maskEmail(email));
            return;
        }

        User user = userOpt.get();

        long recentCount = tokenRepository.countByUserIdAndCreatedAtAfter(
                user.getId(), LocalDateTime.now().minusHours(1));
        if (recentCount >= MAX_REQUESTS_PER_HOUR) {
            // Same answer as for an unknown e-mail: an error here would reveal that the account exists.
            log.info("[MagicLink] Hourly limit reached for user {}", user.getId());
            return;
        }

        // Older links are kept (each is single-use and expires in 15 min): deleting them here would
        // empty the hourly count above, so the limit could never be reached.
        String rawToken = UUID.randomUUID().toString().replace("-", "");
        tokenRepository.save(MagicLinkToken.builder()
                .user(user)
                .token(rawToken)
                .expiresAt(LocalDateTime.now().plusMinutes(TTL_MINUTES))
                .build());

        String magicUrl = appUrl + "/auth/magic-link/verify?token=" + rawToken;
        emailPort.sendMagicLink(user.getEmail(), user.getName(), magicUrl);
        log.info("[MagicLink] Token issued for user {}", user.getId());
    }
}
