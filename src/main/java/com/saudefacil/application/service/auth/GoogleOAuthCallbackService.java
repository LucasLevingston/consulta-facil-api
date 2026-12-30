package com.saudefacil.application.service.auth;

import com.saudefacil.api.dto.auth.LoginResponseDTO;
import com.saudefacil.application.port.in.auth.GoogleOAuthCallbackUseCase;
import com.saudefacil.core.config.GoogleOAuthProperties;
import com.saudefacil.core.security.JwtTokenProvider;
import com.saudefacil.core.util.EmailNormalizer;
import com.saudefacil.core.util.PiiMask;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.auth.GoogleOAuthPort;
import com.saudefacil.domain.port.out.auth.GoogleOAuthPort.GoogleUserInfo;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class GoogleOAuthCallbackService implements GoogleOAuthCallbackUseCase {

    private final GoogleOAuthPort googleOAuthPort;
    private final UserRepositoryPort userRepository;
    private final PatientProfileRepositoryPort patientProfileRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final CreateRefreshTokenService createRefreshTokenService;
    private final UnprovenPasswordRevoker unprovenPasswordRevoker;
    private final GoogleOAuthProperties googleProps;

    @Override
    @Transactional
    public LoginResponseDTO execute(String code) {
        GoogleUserInfo info = googleOAuthPort.exchangeCode(code, googleProps.getRedirectUri());

        User user = userRepository.findByGoogleId(info.sub())
                .orElseGet(() -> findOrCreateByEmail(info));

        if (user.getGoogleId() == null) {
            unprovenPasswordRevoker.revokeIfEmailUnproven(user);
            user.setGoogleId(info.sub());
            user = userRepository.save(user);
        }

        String jwt = jwtTokenProvider.generateToken(user);
        String refreshToken = createRefreshTokenService.createFor(user).getToken();
        log.info("[GoogleOAuth] Callback login userId={} email={}", user.getId(), PiiMask.maskEmail(user.getEmail()));
        return LoginResponseDTO.of(jwt, refreshToken, jwtTokenProvider.getExpiresIn(),
                user.getId(), user.getEmail(), user.getRole());
    }

    private User findOrCreateByEmail(GoogleUserInfo info) {
        return EmailNormalizer.find(info.email(), userRepository::findByEmail)
                .orElseGet(() -> createGoogleUser(info));
    }

    private User createGoogleUser(GoogleUserInfo info) {
        User user = userRepository.save(User.builder()
                .name(info.name())
                .email(EmailNormalizer.normalize(info.email()))
                .googleId(info.sub())
                .imageUrl(info.picture())
                .role(UserRole.PATIENT)
                .build());
        patientProfileRepository.save(PatientProfile.builder().user(user).build());
        log.info("[GoogleOAuth] New user via callback userId={}", user.getId());
        return user;
    }
}
