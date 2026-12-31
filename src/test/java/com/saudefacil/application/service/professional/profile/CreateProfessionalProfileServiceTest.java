package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.CreateProfessionalDTO;
import com.saudefacil.application.port.in.subscription.InitiateProfessionalTrialUseCase;
import com.saudefacil.core.exception.DuplicateResourceException;
import com.saudefacil.core.exception.ResourceNotFoundException;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CreateProfessionalProfileServiceTest {

    @Mock ProfessionalProfileRepositoryPort professionalProfileRepository;
    @Mock UserRepositoryPort userRepository;
    @Mock InitiateProfessionalTrialUseCase initiateProfessionalTrial;

    CreateProfessionalProfileService service;
    User user;

    @BeforeEach
    void setUp() {
        user = User.builder().id("u-1").name("Dra. Ana").email("ana@e.com")
                .password("x").role(UserRole.PROFESSIONAL).build();

        ProfessionalRatingCalculator ratingCalculator = new ProfessionalRatingCalculator();
        ProfessionalConsultationCountCalculator consultationCountCalculator = new ProfessionalConsultationCountCalculator();
        service = new CreateProfessionalProfileService(professionalProfileRepository, userRepository,
                new ProfessionalProfileMapper(ratingCalculator, consultationCountCalculator),
                initiateProfessionalTrial);

        when(professionalProfileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void execute_newLicense_createsProfile() {
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(professionalProfileRepository.existsByLicenseNumber("CRM-NEW")).thenReturn(false);

        var dto = CreateProfessionalDTO.builder()
                .profession(ProfessionalType.MEDICO).specialty(Specialty.CARDIOLOGIA).licenseNumber("CRM-NEW").build();

        var result = service.execute("u-1", dto);

        assertThat(result.getSpecialty()).isEqualTo("CARDIOLOGIA");
        verify(professionalProfileRepository).save(any());
    }

    @Test
    void execute_duplicateLicense_throwsDuplicate() {
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(professionalProfileRepository.existsByLicenseNumber("CRM-12345")).thenReturn(true);

        var dto = CreateProfessionalDTO.builder()
                .profession(ProfessionalType.MEDICO).specialty(Specialty.CARDIOLOGIA).licenseNumber("CRM-12345").build();

        assertThatThrownBy(() -> service.execute("u-1", dto))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void execute_userNotFound_throwsNotFound() {
        when(userRepository.findById("bad")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("bad",
                CreateProfessionalDTO.builder().licenseNumber("X").build()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private CreateProfessionalDTO dtoWithLicense(String license) {
        return CreateProfessionalDTO.builder()
                .profession(ProfessionalType.MEDICO).specialty(Specialty.DERMATOLOGIA).licenseNumber(license).build();
    }

    private ProfessionalProfile existingProfile(ProfessionalProfileStatus status) {
        return ProfessionalProfile.builder().id("prof-1").user(user)
                .profession(ProfessionalType.MEDICO).specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM-OLD-1").status(status).build();
    }

    @Test
    void execute_pendingApplicationExists_throwsPortugueseConflict() {
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(professionalProfileRepository.findByUserId("u-1"))
                .thenReturn(Optional.of(existingProfile(ProfessionalProfileStatus.PENDING_REVIEW)));

        assertThatThrownBy(() -> service.execute("u-1", dtoWithLicense("CRM-NEW-1")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage(CreateProfessionalProfileService.PENDING);
        verify(professionalProfileRepository, never()).save(any());
    }

    @Test
    void execute_alreadyActive_throwsConflict() {
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(professionalProfileRepository.findByUserId("u-1"))
                .thenReturn(Optional.of(existingProfile(ProfessionalProfileStatus.ACTIVE)));

        assertThatThrownBy(() -> service.execute("u-1", dtoWithLicense("CRM-NEW-1")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage(CreateProfessionalProfileService.ALREADY_ACTIVE);
        verify(professionalProfileRepository, never()).save(any());
    }

    @Test
    void execute_rejectedApplicant_appliesAgainWithNewData() {
        ProfessionalProfile rejected = existingProfile(ProfessionalProfileStatus.REJECTED);
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(professionalProfileRepository.findByUserId("u-1")).thenReturn(Optional.of(rejected));

        var result = service.execute("u-1", dtoWithLicense("CRM-NEW-2"));

        assertThat(rejected.getStatus()).isEqualTo(ProfessionalProfileStatus.PENDING_REVIEW);
        assertThat(rejected.getLicenseNumber()).isEqualTo("CRM-NEW-2");
        assertThat(rejected.getSpecialty()).isEqualTo(Specialty.DERMATOLOGIA);
        assertThat(result.getSpecialty()).isEqualTo("DERMATOLOGIA");
        verify(professionalProfileRepository).save(rejected);
        verify(initiateProfessionalTrial).execute("u-1");
    }

    @Test
    void execute_rejectedApplicantWithLicenseOfAnotherProfile_throwsPortugueseConflict() {
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(professionalProfileRepository.findByUserId("u-1"))
                .thenReturn(Optional.of(existingProfile(ProfessionalProfileStatus.REJECTED)));
        when(professionalProfileRepository.existsByLicenseNumberAndIdNot("CRM-TAKEN", "prof-1")).thenReturn(true);

        assertThatThrownBy(() -> service.execute("u-1", dtoWithLicense("CRM-TAKEN")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage(CreateProfessionalProfileService.LICENSE_TAKEN);
        verify(professionalProfileRepository, never()).save(any());
    }

    @Test
    void execute_newApplicantWithTakenLicense_usesPortugueseMessage() {
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(professionalProfileRepository.existsByLicenseNumber("CRM-12345")).thenReturn(true);

        assertThatThrownBy(() -> service.execute("u-1", dtoWithLicense("CRM-12345")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage(CreateProfessionalProfileService.LICENSE_TAKEN);
    }
}
