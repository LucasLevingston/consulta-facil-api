package com.saudefacil.application.service.auth;

import com.saudefacil.core.security.JwtTokenProvider;
import com.saudefacil.domain.entity.RefreshToken;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.auth.GoogleOAuthPort;
import com.saudefacil.domain.port.out.auth.GoogleOAuthPort.GoogleUserInfo;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Google reports the address with the capitals its owner chose; the account must still be found
 * and stored under the normalized address, as the password and magic-link flows do.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GoogleEmailCaseNormalizationTest {

    private static final String STORED = "ana@gmail.com";

    @Mock GoogleOAuthPort googleOAuthPort;
    @Mock UserRepositoryPort userRepository;
    @Mock PatientProfileRepositoryPort patientProfileRepository;
    @Mock JwtTokenProvider jwtTokenProvider;
    @Mock CreateRefreshTokenService createRefreshTokenService;
    @Mock UnprovenPasswordRevoker unprovenPasswordRevoker;

    private GoogleUserInfo info;

    @BeforeEach
    void setUp() {
        info = new GoogleUserInfo("sub-9", "Ana@Gmail.COM", "Ana", "http://pic.jpg");
        when(googleOAuthPort.verifyIdToken("id-token")).thenReturn(info);
        when(jwtTokenProvider.generateToken(any())).thenReturn("jwt");
        when(createRefreshTokenService.createFor(any())).thenReturn(RefreshToken.builder().token("r").build());
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void googleLogin_accountStoredLowercase_isFoundAndLinked() {
        User account = User.builder().id("u-7").name("Ana").email(STORED).role(UserRole.PATIENT).build();
        when(userRepository.findByGoogleId("sub-9")).thenReturn(Optional.empty());
        when(userRepository.findByEmail(STORED)).thenReturn(Optional.of(account));
        GoogleLoginService service = new GoogleLoginService(googleOAuthPort, userRepository, patientProfileRepository,
                jwtTokenProvider, createRefreshTokenService, unprovenPasswordRevoker);

        service.execute("id-token");

        assertThat(account.getGoogleId()).isEqualTo("sub-9");
    }

    @Test
    void googleLogin_newAccount_isStoredWithNormalizedEmail() {
        when(userRepository.findByGoogleId("sub-9")).thenReturn(Optional.empty());
        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());
        GoogleLoginService service = new GoogleLoginService(googleOAuthPort, userRepository, patientProfileRepository,
                jwtTokenProvider, createRefreshTokenService, unprovenPasswordRevoker);

        service.execute("id-token");

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository, atLeastOnce()).save(saved.capture());
        assertThat(saved.getAllValues()).anySatisfy(u -> assertThat(u.getEmail()).isEqualTo(STORED));
    }
}
