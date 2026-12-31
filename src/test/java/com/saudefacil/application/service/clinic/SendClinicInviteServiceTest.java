package com.saudefacil.application.service.clinic;

import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.NotificationStatus;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.saudefacil.domain.port.out.notification.NotificationRepositoryPort;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SendClinicInviteServiceTest {

    @Mock
    NotificationRepositoryPort notificationRepository;

    @Mock
    ClinicRepositoryPort clinicRepository;

    @Mock
    ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Mock
    ClinicMemberRepositoryPort clinicMemberRepository;

    SendClinicInviteService service;
    User owner;
    User professional;
    Clinic clinic;
    ProfessionalProfile professionalProfile;

    @BeforeEach
    void setUp() {
        service = new SendClinicInviteService(
                notificationRepository,
                clinicRepository,
                professionalProfileRepository,
                clinicMemberRepository
        );

        owner = User.builder()
                .id("user-owner")
                .name("Dr. Silva")
                .email("silva@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        professional = User.builder()
                .id("user-professional")
                .name("Dr. Santos")
                .email("santos@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        clinic = Clinic.builder()
                .id("clinic-1")
                .name("Clinic Silva")
                .description("A great clinic")
                .phone("11999999999")
                .address("Rua A, 123")
                .city("São Paulo")
                .state("SP")
                .zipCode("01310100")
                .latitude(-23.5505)
                .longitude(-46.6333)
                .imageUrl("http://example.com/clinic.jpg")
                .owner(owner)
                .status("ACTIVE")
                .build();

        professionalProfile = ProfessionalProfile.builder()
                .id("prof-1")
                .user(professional)
                .build();
    }

    @Test
    void execute_validInviteRequest_sendsInviteSuccessfully() {
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professionalProfile));
        when(clinicMemberRepository.existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1")).thenReturn(false);
        when(notificationRepository.existsByClinicIdAndProfessionalProfileIdAndStatus(
                "clinic-1", "prof-1", NotificationStatus.PENDING)).thenReturn(false);

        service.execute("clinic-1", "prof-1", "user-owner");

        verify(clinicRepository).findByIdForUpdate("clinic-1");
        verify(professionalProfileRepository).findById("prof-1");
        verify(clinicMemberRepository).existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1");
        verify(notificationRepository).existsByClinicIdAndProfessionalProfileIdAndStatus(
                "clinic-1", "prof-1", NotificationStatus.PENDING);
        verify(notificationRepository).save(any());
    }

    @Test
    void execute_clinicNotFound_throwsResourceNotFoundException() {
        when(clinicRepository.findByIdForUpdate("unknown-clinic")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown-clinic", "prof-1", "user-owner"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Clinic");

        verify(clinicRepository).findByIdForUpdate("unknown-clinic");
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void execute_userNotClinicOwner_throwsBadRequestException() {
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));

        assertThatThrownBy(() -> service.execute("clinic-1", "prof-1", "user-other"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only the clinic owner can invite professionals");

        verify(clinicRepository).findByIdForUpdate("clinic-1");
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void execute_professionalNotFound_throwsResourceNotFoundException() {
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));
        when(professionalProfileRepository.findById("unknown-prof")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("clinic-1", "unknown-prof", "user-owner"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Professional");

        verify(clinicRepository).findByIdForUpdate("clinic-1");
        verify(professionalProfileRepository).findById("unknown-prof");
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void execute_professionalAlreadyMember_throwsBadRequestException() {
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professionalProfile));
        when(clinicMemberRepository.existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1")).thenReturn(true);

        assertThatThrownBy(() -> service.execute("clinic-1", "prof-1", "user-owner"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already a member of this clinic");

        verify(clinicRepository).findByIdForUpdate("clinic-1");
        verify(professionalProfileRepository).findById("prof-1");
        verify(clinicMemberRepository).existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1");
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void execute_rejectedApplication_throwsBadRequestAndSendsNoInvite() {
        ProfessionalProfile rejected = ProfessionalProfile.builder()
                .id("prof-rejected")
                .user(professional)
                .status(ProfessionalProfileStatus.REJECTED)
                .build();
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));
        when(professionalProfileRepository.findById("prof-rejected")).thenReturn(Optional.of(rejected));

        assertThatThrownBy(() -> service.execute("clinic-1", "prof-rejected", "user-owner"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Profissional com candidatura recusada não pode ser convidado para uma clínica");

        verify(clinicMemberRepository, never()).existsByClinicIdAndProfessionalProfileId(any(), any());
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void execute_pendingReviewApplication_isNotBlockedByRejectionRule() {
        ProfessionalProfile pending = ProfessionalProfile.builder()
                .id("prof-pending")
                .user(professional)
                .status(ProfessionalProfileStatus.PENDING_REVIEW)
                .build();
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));
        when(professionalProfileRepository.findById("prof-pending")).thenReturn(Optional.of(pending));
        when(clinicMemberRepository.existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-pending")).thenReturn(false);
        when(notificationRepository.existsByClinicIdAndProfessionalProfileIdAndStatus(
                "clinic-1", "prof-pending", NotificationStatus.PENDING)).thenReturn(false);

        service.execute("clinic-1", "prof-pending", "user-owner");

        verify(notificationRepository).save(any());
    }

    @Test
    void execute_pendingInviteAlreadyExists_throwsBadRequestException() {
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professionalProfile));
        when(clinicMemberRepository.existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1")).thenReturn(false);
        when(notificationRepository.existsByClinicIdAndProfessionalProfileIdAndStatus(
                "clinic-1", "prof-1", NotificationStatus.PENDING)).thenReturn(true);

        assertThatThrownBy(() -> service.execute("clinic-1", "prof-1", "user-owner"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("pending invitation already exists");

        verify(clinicRepository).findByIdForUpdate("clinic-1");
        verify(professionalProfileRepository).findById("prof-1");
        verify(clinicMemberRepository).existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1");
        verify(notificationRepository).existsByClinicIdAndProfessionalProfileIdAndStatus(
                "clinic-1", "prof-1", NotificationStatus.PENDING);
        verify(notificationRepository, never()).save(any());
    }
}
