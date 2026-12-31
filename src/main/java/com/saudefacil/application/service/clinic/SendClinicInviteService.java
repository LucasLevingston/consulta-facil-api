package com.saudefacil.application.service.clinic;

import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.Notification;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.NotificationStatus;
import com.saudefacil.domain.enums.NotificationType;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.saudefacil.domain.port.out.notification.NotificationRepositoryPort;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.application.port.in.clinic.SendClinicInviteUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SendClinicInviteService implements SendClinicInviteUseCase {

    private final NotificationRepositoryPort notificationRepository;
    private final ClinicRepositoryPort clinicRepository;
    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final ClinicMemberRepositoryPort clinicMemberRepository;

    @Transactional
    public void execute(String clinicId, String professionalProfileId, String requesterId) {
        Clinic clinic = clinicRepository.findByIdForUpdate(clinicId)
                .orElseThrow(() -> new ResourceNotFoundException("Clinic", clinicId));

        if (!clinic.getOwner().getId().equals(requesterId)) {
            throw new BadRequestException("Only the clinic owner can invite professionals");
        }

        ProfessionalProfile professional = professionalProfileRepository.findById(professionalProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Professional", professionalProfileId));

        if (professional.getStatus() == ProfessionalProfileStatus.REJECTED) {
            throw new BadRequestException("Profissional com candidatura recusada não pode ser convidado para uma clínica");
        }

        if (clinicMemberRepository.existsByClinicIdAndProfessionalProfileId(clinicId, professionalProfileId)) {
            throw new BadRequestException("Professional is already a member of this clinic");
        }

        if (notificationRepository.existsByClinicIdAndProfessionalProfileIdAndStatus(
                clinicId, professionalProfileId, NotificationStatus.PENDING)) {
            throw new BadRequestException("A pending invitation already exists for this professional");
        }

        User targetUser = professional.getUser();

        Notification notification = Notification.builder()
                .type(NotificationType.CLINIC_INVITE)
                .title("Convite para clínica")
                .message("Você foi convidado para fazer parte da clínica " + clinic.getName() + ".")
                .targetUser(targetUser)
                .clinic(clinic)
                .professionalProfile(professional)
                .status(NotificationStatus.PENDING)
                .build();

        notificationRepository.save(notification);
    }
}
