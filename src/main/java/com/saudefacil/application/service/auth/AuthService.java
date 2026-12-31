package com.saudefacil.application.service.auth;

import com.saudefacil.core.util.EmailNormalizer;
import com.saudefacil.api.dto.auth.LoginRequestDTO;
import com.saudefacil.api.dto.auth.LoginResponseDTO;
import com.saudefacil.core.exception.UnauthorizedException;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import com.saudefacil.application.port.in.auth.LoginUseCase;
import com.saudefacil.core.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService implements LoginUseCase {

    private static final String DUMMY_HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    /**
     * One message for every failure that could reveal whether an account exists (unknown e-mail, locked,
     * Google-only, wrong password). The hint points to Google without saying an account is linked to it.
     */
    static final String GENERIC_LOGIN_FAILURE =
            "Não foi possível entrar com este e-mail e senha. Se você costuma entrar com o Google, use “Entrar com Google”.";

    private final UserRepositoryPort userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final CreateRefreshTokenService createRefreshTokenService;

    @Value("${auth.lockout.max-attempts:5}")
    private int maxAttempts;

    @Value("${auth.lockout.duration-minutes:15}")
    private int lockoutDurationMinutes;

    // Failed-login counter must survive the UnauthorizedException thrown after recording it.
    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public LoginResponseDTO execute(LoginRequestDTO request) {
        User user = EmailNormalizer.find(request.getEmail(), userRepository::findByEmail).orElse(null);

        if (user == null) {
            // Timing normalization — prevent email enumeration via response time
            passwordEncoder.matches(request.getPassword(), DUMMY_HASH);
            throw new UnauthorizedException(GENERIC_LOGIN_FAILURE);
        }

        if (user.isCurrentlyLocked()) {
            passwordEncoder.matches(request.getPassword(), DUMMY_HASH);
            throw new UnauthorizedException(GENERIC_LOGIN_FAILURE);
        }

        if (user.getPassword() == null) {
            // Google-only account — prevent timing oracle via dummy hash
            passwordEncoder.matches(request.getPassword(), DUMMY_HASH);
            throw new UnauthorizedException(GENERIC_LOGIN_FAILURE);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            user.recordFailedLogin(maxAttempts, lockoutDurationMinutes);
            if (user.isCurrentlyLocked()) {
                log.warn("Account locked after {} failed attempts: userId={}", user.getFailedLoginAttempts(), user.getId());
            }
            userRepository.save(user);
            throw new UnauthorizedException(GENERIC_LOGIN_FAILURE);
        }

        if (user.getFailedLoginAttempts() > 0 || user.getLockedUntil() != null) {
            user.resetLoginAttempts();
            userRepository.save(user);
        }

        String token = jwtTokenProvider.generateToken(user);
        String refreshToken = createRefreshTokenService.createFor(user).getToken();

        return LoginResponseDTO.of(token, refreshToken, jwtTokenProvider.getExpiresIn(),
                user.getId(), user.getEmail(), user.getRole());
    }
}
