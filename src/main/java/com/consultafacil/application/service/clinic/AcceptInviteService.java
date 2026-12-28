package com.consultafacil.application.service.clinic;
import com.consultafacil.application.service.notification.NotificationMapper;

import com.consultafacil.api.dto.notification.NotificationResponseDTO;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Clinic;
import com.consultafacil.domain.entity.ClinicMember;
import com.consultafacil.domain.entity.ClinicMemberId;
import com.consultafacil.domain.entity.ClinicReceptionist;
import com.consultafacil.domain.entity.Notification;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.NotificationStatus;
import com.consultafacil.domain.enums.NotificationType;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.consultafacil.domain.port.out.notification.NotificationRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import com.consultafacil.application.port.in.clinic.AcceptInviteUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AcceptInviteService implements AcceptInviteUseCase {

    private final NotificationRepositoryPort notificationRepository;
    private final ClinicMemberRepositoryPort clinicMemberRepository;
    private final NotificationMapper notificationMapper;
    private final ClinicReceptionistRepositoryPort clinicReceptionistRepository;
    private final UserRepositoryPort userRepository;

    @Transactional
    public NotificationResponseDTO execute(String notificationId, String userId) {
        Notification notification = getAndValidate(notificationId, userId);

        NotificationType type = notification.getType();
        if (type != NotificationType.CLINIC_INVITE && type != NotificationType.RECEPTIONIST_INVITE) {
            throw new BadRequestException("This notification is not a clinic invitation");
        }
        if (notification.getStatus() != NotificationStatus.PENDING) {
            throw new BadRequestException("This invitation has already been answered");
        }

        if (type == NotificationType.RECEPTIONIST_INVITE) {
            joinAsReceptionist(notification);
        } else {
            joinAsMember(notification);
        }

        notification.setStatus(NotificationStatus.ACCEPTED);
        notificationRepository.save(notification);

        return notificationMapper.toResponseDTO(notification);
    }

    private void joinAsMember(Notification notification) {
        Clinic clinic = notification.getClinic();
        ProfessionalProfile professional = notification.getProfessionalProfile();

        if (clinicMemberRepository.existsByClinicIdAndProfessionalProfileId(clinic.getId(), professional.getId())) {
            throw new BadRequestException("Professional is already a member of this clinic");
        }

        ClinicMember member = ClinicMember.builder()
                .id(new ClinicMemberId(clinic.getId(), professional.getId()))
                .clinic(clinic)
                .professionalProfile(professional)
                .role("MEMBER")
                .build();
        clinicMemberRepository.save(member);
    }

    /**
     * Only a PATIENT becomes RECEPTIONIST. A PROFESSIONAL or ADMIN account is never re-roled: it is refused.
     */
    private void joinAsReceptionist(Notification notification) {
        Clinic clinic = notification.getClinic();
        User user = notification.getTargetUser();
        UserRole role = user.getRole();
        if (role != UserRole.PATIENT && role != UserRole.RECEPTIONIST) {
            throw new BadRequestException("This account cannot work as a receptionist");
        }

        if (!clinicReceptionistRepository.existsByClinicIdAndUserId(clinic.getId(), user.getId())) {
            clinicReceptionistRepository.save(ClinicReceptionist.builder()
                    .id(UUID.randomUUID().toString())
                    .clinic(clinic)
                    .user(user)
                    .build());
        }
        if (role == UserRole.PATIENT) {
            user.setRole(UserRole.RECEPTIONIST);
            userRepository.save(user);
        }
    }

    private Notification getAndValidate(String notificationId, String userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        if (!notification.getTargetUser().getId().equals(userId)) {
            throw new BadRequestException("You do not have permission to access this notification");
        }
        return notification;
    }
}
