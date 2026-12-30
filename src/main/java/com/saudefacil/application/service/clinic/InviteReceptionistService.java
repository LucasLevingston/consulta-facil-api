package com.saudefacil.application.service.clinic;

import com.saudefacil.api.dto.notification.NotificationResponseDTO;
import com.saudefacil.api.dto.receptionist.InviteReceptionistDTO;
import com.saudefacil.application.port.in.clinic.InviteReceptionistUseCase;
import com.saudefacil.application.service.notification.NotificationMapper;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.util.EmailNormalizer;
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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Invites an existing account to work as receptionist. Nothing changes for the invitee until they accept
 * the RECEPTIONIST_INVITE notification (see AcceptInviteService). Professionals and admins are never invited.
 */
@Service
@RequiredArgsConstructor
public class InviteReceptionistService implements InviteReceptionistUseCase {

    private final ClinicRepositoryPort clinicRepository;
    private final UserRepositoryPort userRepository;
    private final ClinicReceptionistRepositoryPort clinicReceptionistRepository;
    private final NotificationRepositoryPort notificationRepository;
    private final NotificationMapper notificationMapper;

    @Transactional
    public NotificationResponseDTO execute(String clinicId, String ownerUserId, InviteReceptionistDTO dto) {
        Clinic clinic = clinicRepository.findByIdForUpdate(clinicId)
                .orElseThrow(() -> new ResourceNotFoundException("Clinic", clinicId));

        if (!clinic.getOwner().getId().equals(ownerUserId)) {
            throw new BadRequestException("Only clinic owner can invite receptionists");
        }

        User invitee = EmailNormalizer.find(dto.getEmail(), userRepository::findByEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User with email " + dto.getEmail(), dto.getEmail()));

        if (invitee.getRole() == UserRole.PROFESSIONAL || invitee.getRole() == UserRole.ADMIN) {
            throw new BadRequestException("Professionals and admins cannot be invited as receptionists");
        }
        if (clinicReceptionistRepository.existsByClinicIdAndUserId(clinicId, invitee.getId())) {
            throw new BadRequestException("User is already a receptionist of this clinic");
        }
        if (notificationRepository.existsByClinicIdAndTargetUserIdAndTypeAndStatus(
                clinicId, invitee.getId(), NotificationType.RECEPTIONIST_INVITE, NotificationStatus.PENDING)) {
            throw new BadRequestException("A pending receptionist invitation already exists for this user");
        }

        Notification invitation = Notification.builder()
                .type(NotificationType.RECEPTIONIST_INVITE)
                .title("Convite para recepção")
                .message("Você foi convidado para trabalhar como recepcionista da clínica " + clinic.getName() + ".")
                .targetUser(invitee)
                .clinic(clinic)
                .status(NotificationStatus.PENDING)
                .build();

        return notificationMapper.toResponseDTO(notificationRepository.save(invitation));
    }
}
