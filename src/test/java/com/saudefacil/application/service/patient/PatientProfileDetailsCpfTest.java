package com.saudefacil.application.service.patient;

import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.patient.EmergencyContactRepositoryPort;
import com.saudefacil.domain.port.out.patient.MedicalRecordRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PatientProfileDetailsCpfTest {

    @Mock UserRepositoryPort userRepository;
    @Mock EmergencyContactRepositoryPort emergencyContactRepository;
    @Mock MedicalRecordRepositoryPort medicalRecordRepository;

    PatientProfileDetails details;
    PatientProfile profile;
    User user;

    @BeforeEach
    void setUp() {
        details = new PatientProfileDetails(userRepository, emergencyContactRepository, medicalRecordRepository);
        user = User.builder().id("user-1").name("Paciente").email("paciente@example.com")
                .password("hashed").role(UserRole.PATIENT).build();
        profile = PatientProfile.builder().id("pat-1").user(user).build();
    }

    @Test
    void apply_validCpfWithMask_isStoredDigitsOnly() {
        when(userRepository.existsByCpf("52998224725")).thenReturn(false);

        details.apply(profile, Map.of("cpf", "529.982.247-25"));

        assertThat(user.getCpf()).isEqualTo("52998224725");
        verify(userRepository).save(user);
    }

    @Test
    void apply_elevenDigitsWithWrongCheckDigit_isRejected() {
        assertThatThrownBy(() -> details.apply(profile, Map.of("cpf", "12345678901")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("CPF is invalid or already in use");

        assertThat(user.getCpf()).isNull();
        verify(userRepository, never()).existsByCpf(any());
    }

    @Test
    void apply_repeatedDigits_isRejected() {
        assertThatThrownBy(() -> details.apply(profile, Map.of("cpf", "111.111.111-11")))
                .isInstanceOf(BadRequestException.class);

        assertThat(user.getCpf()).isNull();
    }

    @Test
    void apply_cpfAlreadyInUseByAnotherAccount_isRejected() {
        when(userRepository.existsByCpf("52998224725")).thenReturn(true);

        assertThatThrownBy(() -> details.apply(profile, Map.of("cpf", "52998224725")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("CPF is invalid or already in use");

        assertThat(user.getCpf()).isNull();
    }

    @Test
    void apply_sameCpfAlreadyOnAccount_isAcceptedWithoutLookup() {
        user.setCpf("52998224725");

        details.apply(profile, Map.of("cpf", "529.982.247-25"));

        assertThat(user.getCpf()).isEqualTo("52998224725");
        verify(userRepository, never()).existsByCpf(any());
    }
}
