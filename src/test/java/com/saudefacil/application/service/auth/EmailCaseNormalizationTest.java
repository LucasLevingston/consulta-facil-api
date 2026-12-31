package com.saudefacil.application.service.auth;

import com.saudefacil.api.dto.auth.LoginRequestDTO;
import com.saudefacil.api.dto.user.CreateUserDTO;
import com.saudefacil.application.port.in.referral.GetOrCreateReferralCodeUseCase;
import com.saudefacil.application.port.in.wallet.CreateWalletUseCase;
import com.saudefacil.application.service.magiclink.RequestMagicLinkService;
import com.saudefacil.application.service.passwordreset.ForgotPasswordService;
import com.saudefacil.application.service.user.RegisterUserService;
import com.saudefacil.application.service.user.UserMapper;
import com.saudefacil.core.exception.DuplicateResourceException;
import com.saudefacil.core.exception.UnauthorizedException;
import com.saudefacil.core.security.JwtTokenProvider;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.EmailPort;
import com.saudefacil.domain.port.out.auth.MagicLinkTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.PasswordResetTokenRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * An address typed with other capitals must reach the same account: accounts are stored lowercase
 * and every lookup by e-mail goes through the same normalization.
 */
@ExtendWith(MockitoExtension.class)
class EmailCaseNormalizationTest {

    private static final String TYPED = "  Ana@Example.COM ";
    private static final String STORED = "ana@example.com";

    @Mock UserRepositoryPort userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtTokenProvider jwtTokenProvider;
    @Mock CreateRefreshTokenService createRefreshTokenService;
    @Mock PasswordResetTokenRepositoryPort passwordResetTokenRepository;
    @Mock MagicLinkTokenRepositoryPort magicLinkTokenRepository;
    @Mock EmailPort emailPort;
    @Mock PatientProfileRepositoryPort patientProfileRepository;
    @Mock CreateWalletUseCase createWalletUseCase;
    @Mock GetOrCreateReferralCodeUseCase getOrCreateReferralCodeUseCase;
    @Mock UserMapper userMapper;

    private User account;

    @BeforeEach
    void setUp() {
        account = User.builder()
                .id("user-1")
                .name("Ana Souza")
                .email(STORED)
                .password("hashed")
                .role(UserRole.PATIENT)
                .build();
    }

    @Test
    void login_typedWithCapitals_looksUpNormalizedAddress() {
        AuthService service = new AuthService(userRepository, passwordEncoder, jwtTokenProvider,
                createRefreshTokenService);

        assertThatThrownBy(() -> service.execute(new LoginRequestDTO(TYPED, "senha-qualquer")))
                .isInstanceOf(UnauthorizedException.class);

        verify(userRepository).findByEmail(STORED);
        // Falls back to the typed address for accounts saved before normalization.
        verify(userRepository).findByEmail(TYPED);
    }

    @Test
    void forgotPassword_typedWithCapitals_sendsResetToTheAccount() {
        ForgotPasswordService service = new ForgotPasswordService(userRepository, passwordResetTokenRepository,
                emailPort);
        when(userRepository.findByEmail(STORED)).thenReturn(Optional.of(account));

        service.execute(TYPED);

        verify(emailPort).sendPasswordReset(eq(STORED), anyString(), anyString());
    }

    @Test
    void magicLink_typedWithCapitals_sendsLinkToTheAccount() {
        RequestMagicLinkService service = new RequestMagicLinkService(userRepository, magicLinkTokenRepository,
                emailPort);
        when(userRepository.findByEmail(STORED)).thenReturn(Optional.of(account));

        service.execute(TYPED);

        verify(emailPort).sendMagicLink(eq(STORED), anyString(), anyString());
    }

    @Test
    void register_typedWithCapitals_storesLowercaseAddress() {
        RegisterUserService service = new RegisterUserService(userRepository, patientProfileRepository,
                passwordEncoder, createWalletUseCase, getOrCreateReferralCodeUseCase, userMapper);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            saved.setId("user-2");
            return saved;
        });
        CreateUserDTO dto = CreateUserDTO.builder()
                .name("Ana Souza")
                .email(TYPED)
                .password("senha-forte-1")
                .build();

        service.execute(dto);

        verify(userRepository).existsByEmail(STORED);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo(STORED);
    }

    @Test
    void register_sameAddressWithOtherCapitals_isRejectedAsDuplicate() {
        RegisterUserService service = new RegisterUserService(userRepository, patientProfileRepository,
                passwordEncoder, createWalletUseCase, getOrCreateReferralCodeUseCase, userMapper);
        when(userRepository.existsByEmail(STORED)).thenReturn(true);
        CreateUserDTO dto = CreateUserDTO.builder()
                .name("Ana Souza")
                .email("ANA@example.com")
                .password("senha-forte-1")
                .build();

        assertThatThrownBy(() -> service.execute(dto))
                .isInstanceOf(DuplicateResourceException.class);
        verify(userRepository, never()).save(any(User.class));
    }
}
