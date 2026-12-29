package com.saudefacil.application.service.user;

import com.saudefacil.api.dto.user.CreateUserDTO;
import com.saudefacil.application.port.in.referral.GetOrCreateReferralCodeUseCase;
import com.saudefacil.application.port.in.wallet.CreateWalletUseCase;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegisterUserServiceConsentTest {

    @Mock
    UserRepositoryPort userRepository;

    @Mock
    PatientProfileRepositoryPort patientProfileRepository;

    @Mock
    PasswordEncoder passwordEncoder;

    @Mock
    CreateWalletUseCase createWalletUseCase;

    @Mock
    GetOrCreateReferralCodeUseCase getOrCreateReferralCodeUseCase;

    @Mock
    UserMapper userMapper;

    @InjectMocks
    RegisterUserService service;

    @Test
    void execute_recordsTheAcceptedTermsVersion() {
        User saved = register("1");

        assertThat(saved.getConsentVersion()).isEqualTo("1");
        assertThat(saved.getConsentGivenAt()).isNotNull();
    }

    @Test
    void execute_withoutAcceptance_recordsNoConsent() {
        User saved = register(null);

        assertThat(saved.getConsentVersion()).isNull();
        assertThat(saved.getConsentGivenAt()).isNull();
    }

    private User register(String termsVersion) {
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        service.execute(CreateUserDTO.builder()
                .name("Pessoa de Teste")
                .email("teste@example.com")
                .password("password123")
                .acceptedTermsVersion(termsVersion)
                .build());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        return captor.getValue();
    }
}
