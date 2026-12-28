package com.consultafacil.application.service.clinic;

import com.consultafacil.api.dto.notification.NotificationResponseDTO;
import com.consultafacil.application.service.notification.NotificationMapper;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Clinic;
import com.consultafacil.domain.entity.Notification;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.NotificationStatus;
import com.consultafacil.domain.enums.NotificationType;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import com.consultafacil.domain.port.out.notification.NotificationRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AcceptInviteServiceTest {

    @Mock
    NotificationRepositoryPort notificationRepository;

    @Mock
    ClinicMemberRepositoryPort clinicMemberRepository;

    @Mock
    ClinicReceptionistRepositoryPort clinicReceptionistRepository;

    @Mock
    UserRepositoryPort userRepository;

    @Mock
    NotificationMapper notificationMapper;

    AcceptInviteService service;
    User owner;
    User targetUser;
    User professional;
    Clinic clinic;
    ProfessionalProfile professionalProfile;
    Notification notification;

    @BeforeEach
    void setUp() {
        service = new AcceptInviteService(notificationRepository, clinicMemberRepository, notificationMapper,
                clinicReceptionistRepository, userRepository);

        owner = User.builder()
                .id("user-owner")
                .name("Dr. Silva")
                .email("silva@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        targetUser = User.builder()
                .id("user-target")
                .name("Dr. Santos")
                .email("santos@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        professional = User.builder()
                .id("user-prof")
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

        notification = Notification.builder()
                .id("notification-1")
                .type(NotificationType.CLINIC_INVITE)
                .title("Clinic Invite")
                .message("You have been invited to join Clinic Silva")
                .targetUser(targetUser)
                .clinic(clinic)
                .professionalProfile(professionalProfile)
                .status(NotificationStatus.PENDING)
                .build();
    }

    @Test
    void execute_validClinicInvite_acceptsInviteSuccessfully() {
        NotificationResponseDTO responseDTO = NotificationResponseDTO.builder()
                .id("notification-1")
                .type(NotificationType.CLINIC_INVITE)
                .title("Clinic Invite")
                .message("You have been invited to join Clinic Silva")
                .status(NotificationStatus.ACCEPTED)
                .build();

        when(notificationRepository.findById("notification-1")).thenReturn(Optional.of(notification));
        when(clinicMemberRepository.existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1")).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);
        when(notificationMapper.toResponseDTO(notification)).thenReturn(responseDTO);

        NotificationResponseDTO result = service.execute("notification-1", "user-target");

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("notification-1");
        assertThat(result.getStatus()).isEqualTo(NotificationStatus.ACCEPTED);

        verify(notificationRepository).findById("notification-1");
        verify(clinicMemberRepository).existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1");
        verify(clinicMemberRepository).save(any());
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void execute_notificationNotFound_throwsResourceNotFoundException() {
        when(notificationRepository.findById("unknown-notification")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown-notification", "user-target"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Notification");

        verify(notificationRepository).findById("unknown-notification");
    }

    @Test
    void execute_userNotOwnerOfNotification_throwsBadRequestException() {
        when(notificationRepository.findById("notification-1")).thenReturn(Optional.of(notification));

        assertThatThrownBy(() -> service.execute("notification-1", "user-other"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("do not have permission");

        verify(notificationRepository).findById("notification-1");
    }

    @Test
    void execute_notClinicInviteType_throwsBadRequestException() {
        Notification otherNotification = Notification.builder()
                .id("notification-2")
                .type(NotificationType.APPOINTMENT_CONFIRMED)
                .title("Appointment Confirmed")
                .message("Your appointment has been confirmed")
                .targetUser(targetUser)
                .status(NotificationStatus.PENDING)
                .build();

        when(notificationRepository.findById("notification-2")).thenReturn(Optional.of(otherNotification));

        assertThatThrownBy(() -> service.execute("notification-2", "user-target"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not a clinic invitation");

        verify(notificationRepository).findById("notification-2");
    }

    @Test
    void execute_invitationAlreadyAnswered_throwsBadRequestException() {
        Notification answeredNotification = Notification.builder()
                .id("notification-1")
                .type(NotificationType.CLINIC_INVITE)
                .title("Clinic Invite")
                .message("You have been invited to join Clinic Silva")
                .targetUser(targetUser)
                .clinic(clinic)
                .professionalProfile(professionalProfile)
                .status(NotificationStatus.ACCEPTED)
                .build();

        when(notificationRepository.findById("notification-1")).thenReturn(Optional.of(answeredNotification));

        assertThatThrownBy(() -> service.execute("notification-1", "user-target"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already been answered");

        verify(notificationRepository).findById("notification-1");
    }

    @Test
    void execute_professionalAlreadyMember_throwsBadRequestException() {
        when(notificationRepository.findById("notification-1")).thenReturn(Optional.of(notification));
        when(clinicMemberRepository.existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1")).thenReturn(true);

        assertThatThrownBy(() -> service.execute("notification-1", "user-target"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already a member");

        verify(notificationRepository).findById("notification-1");
        verify(clinicMemberRepository).existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1");
    }

    @Test
    void execute_invitationDeclined_throwsBadRequestException() {
        Notification declinedNotification = Notification.builder()
                .id("notification-1")
                .type(NotificationType.CLINIC_INVITE)
                .title("Clinic Invite")
                .message("You have been invited to join Clinic Silva")
                .targetUser(targetUser)
                .clinic(clinic)
                .professionalProfile(professionalProfile)
                .status(NotificationStatus.DECLINED)
                .build();

        when(notificationRepository.findById("notification-1")).thenReturn(Optional.of(declinedNotification));

        assertThatThrownBy(() -> service.execute("notification-1", "user-target"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already been answered");

        verify(notificationRepository).findById("notification-1");
    }
}
