package com.saudefacil.application.service.clinic;

import com.saudefacil.api.dto.notification.NotificationResponseDTO;
import com.saudefacil.api.dto.receptionist.InviteReceptionistDTO;
import com.saudefacil.application.service.notification.NotificationMapper;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.Notification;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.NotificationStatus;
import com.saudefacil.domain.enums.NotificationType;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.saudefacil.domain.port.out.notification.NotificationRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InviteReceptionistServiceTest {

    @Mock
    ClinicRepositoryPort clinicRepository;

    @Mock
    UserRepositoryPort userRepository;

    @Mock
    ClinicReceptionistRepositoryPort clinicReceptionistRepository;

    @Mock
    NotificationRepositoryPort notificationRepository;

    @Mock
    NotificationMapper notificationMapper;

    InviteReceptionistService service;
    User owner;
    User receptionist;
    Clinic clinic;
    InviteReceptionistDTO inviteDto;

    @BeforeEach
    void setUp() {
        service = new InviteReceptionistService(
                clinicRepository,
                userRepository,
                clinicReceptionistRepository,
                notificationRepository,
                notificationMapper
        );

        owner = User.builder()
                .id("owner-1")
                .name("Dr. Silva")
                .email("silva@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        receptionist = User.builder()
                .id("receptionist-1")
                .name("Maria Santos")
                .email("maria@example.com")
                .role(UserRole.PATIENT)
                .build();

        clinic = Clinic.builder()
                .id("clinic-1")
                .name("Clinic Silva")
                .owner(owner)
                .status("ACTIVE")
                .build();

        inviteDto = new InviteReceptionistDTO();
        inviteDto.setEmail("maria@example.com");
    }

    @Test
    void execute_validInvite_createsPendingNotificationWithoutChangingRole() {
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));
        when(userRepository.findByEmail("maria@example.com")).thenReturn(Optional.of(receptionist));
        when(clinicReceptionistRepository.existsByClinicIdAndUserId("clinic-1", "receptionist-1")).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));
        NotificationResponseDTO dto = NotificationResponseDTO.builder().id("notification-1").build();
        when(notificationMapper.toResponseDTO(any(Notification.class))).thenReturn(dto);

        NotificationResponseDTO result = service.execute("clinic-1", "owner-1", inviteDto);

        assertThat(result.getId()).isEqualTo("notification-1");
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification saved = captor.getValue();
        assertThat(saved.getType()).isEqualTo(NotificationType.RECEPTIONIST_INVITE);
        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(saved.getTargetUser()).isSameAs(receptionist);
        assertThat(saved.getClinic()).isSameAs(clinic);
        assertThat(receptionist.getRole()).isEqualTo(UserRole.PATIENT);
        verify(userRepository, never()).save(any());
        verify(clinicReceptionistRepository, never()).save(any());
    }

    @Test
    void execute_emailTypedWithOtherCapitals_invitesNormalizedAccount() {
        inviteDto.setEmail("Maria@Example.COM");
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));
        when(userRepository.findByEmail("maria@example.com")).thenReturn(Optional.of(receptionist));
        when(clinicReceptionistRepository.existsByClinicIdAndUserId("clinic-1", "receptionist-1")).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));
        when(notificationMapper.toResponseDTO(any(Notification.class)))
                .thenReturn(NotificationResponseDTO.builder().id("notification-2").build());

        NotificationResponseDTO result = service.execute("clinic-1", "owner-1", inviteDto);

        assertThat(result.getId()).isEqualTo("notification-2");
        verify(userRepository, never()).findByEmail("Maria@Example.COM");
    }

    @Test
    void execute_clinicNotFound_throwsResourceNotFoundException() {
        when(clinicRepository.findByIdForUpdate("unknown-clinic")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown-clinic", "owner-1", inviteDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Clinic");

        verify(userRepository, never()).findByEmail(any());
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void execute_userNotClinicOwner_throwsBadRequestException() {
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));

        assertThatThrownBy(() -> service.execute("clinic-1", "other-user", inviteDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only clinic owner can invite receptionists");

        verify(userRepository, never()).findByEmail(any());
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void execute_userNotFound_throwsResourceNotFoundException() {
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));
        when(userRepository.findByEmail("maria@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("clinic-1", "owner-1", inviteDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User with email");

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void execute_professionalInvitee_isRefusedAndNothingIsCreated() {
        receptionist.setRole(UserRole.PROFESSIONAL);
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));
        when(userRepository.findByEmail("maria@example.com")).thenReturn(Optional.of(receptionist));

        assertThatThrownBy(() -> service.execute("clinic-1", "owner-1", inviteDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Professionals and admins cannot be invited");

        assertThat(receptionist.getRole()).isEqualTo(UserRole.PROFESSIONAL);
        verify(notificationRepository, never()).save(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void execute_adminInvitee_isRefusedAndNothingIsCreated() {
        receptionist.setRole(UserRole.ADMIN);
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));
        when(userRepository.findByEmail("maria@example.com")).thenReturn(Optional.of(receptionist));

        assertThatThrownBy(() -> service.execute("clinic-1", "owner-1", inviteDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Professionals and admins cannot be invited");

        assertThat(receptionist.getRole()).isEqualTo(UserRole.ADMIN);
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void execute_userAlreadyReceptionist_throwsBadRequestException() {
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));
        when(userRepository.findByEmail("maria@example.com")).thenReturn(Optional.of(receptionist));
        when(clinicReceptionistRepository.existsByClinicIdAndUserId("clinic-1", "receptionist-1")).thenReturn(true);

        assertThatThrownBy(() -> service.execute("clinic-1", "owner-1", inviteDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already a receptionist of this clinic");

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void execute_pendingInvitationAlreadyExists_throwsBadRequestException() {
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));
        when(userRepository.findByEmail("maria@example.com")).thenReturn(Optional.of(receptionist));
        when(notificationRepository.existsByClinicIdAndTargetUserIdAndTypeAndStatus(
                "clinic-1", "receptionist-1", NotificationType.RECEPTIONIST_INVITE, NotificationStatus.PENDING))
                .thenReturn(true);

        assertThatThrownBy(() -> service.execute("clinic-1", "owner-1", inviteDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("pending receptionist invitation already exists");

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void execute_locksClinicBeforeCheckingForPendingInvitation() {
        when(clinicRepository.findByIdForUpdate("clinic-1")).thenReturn(Optional.of(clinic));
        when(userRepository.findByEmail("maria@example.com")).thenReturn(Optional.of(receptionist));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));
        when(notificationMapper.toResponseDTO(any(Notification.class)))
                .thenReturn(NotificationResponseDTO.builder().id("notification-3").build());

        service.execute("clinic-1", "owner-1", inviteDto);

        InOrder inOrder = inOrder(clinicRepository, notificationRepository);
        inOrder.verify(clinicRepository).findByIdForUpdate("clinic-1");
        inOrder.verify(notificationRepository).existsByClinicIdAndTargetUserIdAndTypeAndStatus(
                "clinic-1", "receptionist-1", NotificationType.RECEPTIONIST_INVITE, NotificationStatus.PENDING);
        inOrder.verify(notificationRepository).save(any(Notification.class));
    }
}
