package com.saudefacil.application.service.professional.profile;

import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.ProfessionalType;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ApproveApplicationServiceTest {

    @Mock ProfessionalProfileRepositoryPort professionalProfileRepository;
    @Mock UserRepositoryPort userRepository;

    ApproveApplicationService service;
    ProfessionalProfile profile;

    @BeforeEach
    void setUp() {
        User user = User.builder().id("u-1").name("Dra. Ana").email("ana@e.com")
                .password("x").role(UserRole.PROFESSIONAL).build();

        profile = ProfessionalProfile.builder()
                .id("prof-1")
                .user(user)
                .profession(ProfessionalType.MEDICO)
                .specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM-12345")
                .status(ProfessionalProfileStatus.PENDING_REVIEW)
                .build();

        ProfessionalRatingCalculator ratingCalculator = new ProfessionalRatingCalculator();
        ProfessionalConsultationCountCalculator consultationCountCalculator = new ProfessionalConsultationCountCalculator();
        service = new ApproveApplicationService(professionalProfileRepository, userRepository,
                new ProfessionalProfileMapper(ratingCalculator, consultationCountCalculator));

        when(professionalProfileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void execute_pendingProfile_changesStatusToActive() {
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(profile));

        service.execute("prof-1");

        assertThat(profile.getStatus()).isEqualTo(ProfessionalProfileStatus.ACTIVE);
        verify(professionalProfileRepository).save(profile);
    }

    @Test
    void execute_applicantIsAdmin_keepsAdminRole() {
        User admin = profile.getUser();
        admin.setRole(UserRole.ADMIN);
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(profile));

        service.execute("prof-1");

        assertThat(admin.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(profile.getStatus()).isEqualTo(ProfessionalProfileStatus.ACTIVE);
    }

    @Test
    void execute_applicantIsPatient_isPromotedToProfessional() {
        User patient = profile.getUser();
        patient.setRole(UserRole.PATIENT);
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(profile));

        service.execute("prof-1");

        assertThat(patient.getRole()).isEqualTo(UserRole.PROFESSIONAL);
    }
}
