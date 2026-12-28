package com.consultafacil.application.service.clinic;

import com.consultafacil.api.dto.notification.NotificationResponseDTO;
import com.consultafacil.application.service.notification.NotificationMapper;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.domain.entity.Clinic;
import com.consultafacil.domain.entity.ClinicMember;
import com.consultafacil.domain.entity.ClinicReceptionist;
import com.consultafacil.domain.entity.Notification;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.NotificationStatus;
import com.consultafacil.domain.enums.NotificationType;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.consultafacil.domain.port.out.notification.NotificationRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Consent flow for RECEPTIONIST_INVITE: accepting makes the role change, declining changes nothing. */
@ExtendWith(MockitoExtension.class)
class ReceptionistInviteConsentServiceTest {

    static final String NOTIFICATION_ID = "notification-1";
    static final String CLINIC_ID = "clinic-1";

    @Mock NotificationRepositoryPort notificationRepository;
    @Mock ClinicMemberRepositoryPort clinicMemberRepository;
    @Mock NotificationMapper notificationMapper;
    @Mock ClinicReceptionistRepositoryPort clinicReceptionistRepository;
    @Mock UserRepositoryPort userRepository;

    AcceptInviteService acceptService;
    DeclineInviteService declineService;
    Clinic clinic;

    @BeforeEach
    void setUp() {
        acceptService = new AcceptInviteService(notificationRepository, clinicMemberRepository,
                notificationMapper, clinicReceptionistRepository, userRepository);
        declineService = new DeclineInviteService(notificationRepository, notificationMapper);
        User owner = User.builder().id("owner-1").role(UserRole.PROFESSIONAL).build();
        clinic = Clinic.builder().id(CLINIC_ID).name("Clinic Silva").owner(owner).status("ACTIVE").build();
    }

    private Notification pendingInvite(User target) {
        return Notification.builder()
                .id(NOTIFICATION_ID)
                .type(NotificationType.RECEPTIONIST_INVITE)
                .status(NotificationStatus.PENDING)
                .targetUser(target)
                .clinic(clinic)
                .build();
    }

    private static User userWithRole(String id, UserRole role) {
        return User.builder().id(id).role(role).build();
    }

    @Test
    void accept_patientInvitee_becomesReceptionistOfTheClinic() {
        User patient = userWithRole("patient-1", UserRole.PATIENT);
        Notification invite = pendingInvite(patient);
        when(notificationRepository.findById(NOTIFICATION_ID)).thenReturn(Optional.of(invite));
        when(clinicReceptionistRepository.existsByClinicIdAndUserId(CLINIC_ID, "patient-1")).thenReturn(false);
        when(notificationMapper.toResponseDTO(any(Notification.class)))
                .thenReturn(NotificationResponseDTO.builder().id(NOTIFICATION_ID).build());

        acceptService.execute(NOTIFICATION_ID, "patient-1");

        assertThat(patient.getRole()).isEqualTo(UserRole.RECEPTIONIST);
        verify(userRepository).save(patient);
        ArgumentCaptor<ClinicReceptionist> entry = ArgumentCaptor.forClass(ClinicReceptionist.class);
        verify(clinicReceptionistRepository).save(entry.capture());
        assertThat(entry.getValue().getClinic()).isSameAs(clinic);
        assertThat(entry.getValue().getUser()).isSameAs(patient);
        assertThat(invite.getStatus()).isEqualTo(NotificationStatus.ACCEPTED);
        verify(clinicMemberRepository, never()).save(any(ClinicMember.class));
    }

    @Test
    void accept_alreadyReceptionistOfClinic_doesNotDuplicateTheEntry() {
        User recep = userWithRole("recep-1", UserRole.RECEPTIONIST);
        Notification invite = pendingInvite(recep);
        when(notificationRepository.findById(NOTIFICATION_ID)).thenReturn(Optional.of(invite));
        when(clinicReceptionistRepository.existsByClinicIdAndUserId(CLINIC_ID, "recep-1")).thenReturn(true);
        when(notificationMapper.toResponseDTO(any(Notification.class)))
                .thenReturn(NotificationResponseDTO.builder().id(NOTIFICATION_ID).build());

        acceptService.execute(NOTIFICATION_ID, "recep-1");

        assertThat(recep.getRole()).isEqualTo(UserRole.RECEPTIONIST);
        verify(clinicReceptionistRepository, never()).save(any(ClinicReceptionist.class));
        verify(userRepository, never()).save(any(User.class));
        assertThat(invite.getStatus()).isEqualTo(NotificationStatus.ACCEPTED);
    }

    @Test
    void accept_professionalInvitee_isRefusedAndRoleIsKept() {
        User professional = userWithRole("prof-1", UserRole.PROFESSIONAL);
        Notification invite = pendingInvite(professional);
        when(notificationRepository.findById(NOTIFICATION_ID)).thenReturn(Optional.of(invite));

        assertThatThrownBy(() -> acceptService.execute(NOTIFICATION_ID, "prof-1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cannot work as a receptionist");

        assertThat(professional.getRole()).isEqualTo(UserRole.PROFESSIONAL);
        assertThat(invite.getStatus()).isEqualTo(NotificationStatus.PENDING);
        verify(userRepository, never()).save(any(User.class));
        verify(clinicReceptionistRepository, never()).save(any(ClinicReceptionist.class));
    }

    @Test
    void accept_adminInvitee_isRefusedAndRoleIsKept() {
        User admin = userWithRole("admin-1", UserRole.ADMIN);
        Notification invite = pendingInvite(admin);
        when(notificationRepository.findById(NOTIFICATION_ID)).thenReturn(Optional.of(invite));

        assertThatThrownBy(() -> acceptService.execute(NOTIFICATION_ID, "admin-1"))
                .isInstanceOf(BadRequestException.class);

        assertThat(admin.getRole()).isEqualTo(UserRole.ADMIN);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void accept_byAnotherUser_isRefused() {
        Notification invite = pendingInvite(userWithRole("patient-1", UserRole.PATIENT));
        when(notificationRepository.findById(NOTIFICATION_ID)).thenReturn(Optional.of(invite));

        assertThatThrownBy(() -> acceptService.execute(NOTIFICATION_ID, "patient-2"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("do not have permission");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void accept_alreadyAnswered_isRefused() {
        Notification invite = pendingInvite(userWithRole("patient-1", UserRole.PATIENT));
        invite.setStatus(NotificationStatus.DECLINED);
        when(notificationRepository.findById(NOTIFICATION_ID)).thenReturn(Optional.of(invite));

        assertThatThrownBy(() -> acceptService.execute(NOTIFICATION_ID, "patient-1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already been answered");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void decline_receptionistInvite_leavesRoleAndMembershipUntouched() {
        User patient = userWithRole("patient-1", UserRole.PATIENT);
        Notification invite = pendingInvite(patient);
        when(notificationRepository.findById(NOTIFICATION_ID)).thenReturn(Optional.of(invite));
        when(notificationMapper.toResponseDTO(any(Notification.class)))
                .thenReturn(NotificationResponseDTO.builder().id(NOTIFICATION_ID).build());

        declineService.execute(NOTIFICATION_ID, "patient-1");

        assertThat(invite.getStatus()).isEqualTo(NotificationStatus.DECLINED);
        assertThat(patient.getRole()).isEqualTo(UserRole.PATIENT);
        verify(notificationRepository).save(invite);
    }
}
