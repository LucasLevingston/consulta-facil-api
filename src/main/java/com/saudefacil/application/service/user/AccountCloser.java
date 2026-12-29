package com.saudefacil.application.service.user;

import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.DocumentType;
import com.saudefacil.domain.port.out.StoragePort;
import com.saudefacil.domain.port.out.auth.MagicLinkTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.PasswordResetTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.RefreshTokenRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Closes an account without removing records. Only sessions, access tokens and the profile photo are
 * deleted. When there are clinical records, the identification linked to them is kept too (LGPD
 * art. 16, I; Lei 13.787/2018 requires at least 20 years); otherwise the account is anonymized.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccountCloser {

    private final RefreshTokenRepositoryPort refreshTokens;
    private final PasswordResetTokenRepositoryPort passwordResetTokens;
    private final MagicLinkTokenRepositoryPort magicLinkTokens;
    private final StoragePort storage;

    public void close(User user) {
        refreshTokens.deleteByUserId(user.getId());
        passwordResetTokens.deleteByUserId(user.getId());
        magicLinkTokens.deleteByUserId(user.getId());
        removePhoto(user);
        if (user.getProfessionalProfile() != null) {
            user.getProfessionalProfile().withdrawFromSearch();
        }
        user.setPassword(null);
        user.setGoogleId(null);
        user.setEmailNotificationsEnabled(false);
        user.setWhatsappNotificationsEnabled(false);
        user.setDeletedAt(LocalDateTime.now());
        if (!hasClinicalRecords(user)) {
            anonymize(user);
        }
    }

    // An unavailable storage must not stop the account from being closed.
    private void removePhoto(User user) {
        if (user.getImageId() != null) {
            try {
                storage.deletePublic(user.getImageId());
            } catch (RuntimeException e) {
                log.error("[AccountCloser] Photo left in storage, remove manually: {}", user.getImageId(), e);
            }
        }
        user.setImageUrl(null);
        user.setImageId(null);
    }

    // Prescriptions, exams and clinical notes always hang from an appointment.
    private boolean hasClinicalRecords(User user) {
        PatientProfile patient = user.getPatientProfile();
        ProfessionalProfile professional = user.getProfessionalProfile();
        return (professional != null && !professional.getAppointments().isEmpty())
                || (patient != null && (!patient.getAppointments().isEmpty()
                || patient.getMedicalRecord() != null
                || !patient.getVaccines().isEmpty()
                || patient.getDocuments().stream().anyMatch(d -> d.getDocumentType() == DocumentType.OTHER)));
    }

    private void anonymize(User user) {
        user.setName("Usuário Removido");
        user.setEmail("deleted-" + user.getId() + "@removed.saudefacil.invalid");
        user.setCpf(null);
        user.setPhone(null);
        user.setBirthDate(null);
        user.setGender(null);
    }
}
