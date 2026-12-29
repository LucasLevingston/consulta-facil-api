package com.saudefacil.application.service.user;

import com.saudefacil.application.service.whatsapp.PhoneNumberUtils;
import com.saudefacil.domain.entity.PatientDocument;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.DocumentType;
import com.saudefacil.domain.port.out.StoragePort;
import com.saudefacil.domain.port.out.auth.MagicLinkTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.PasswordResetTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.RefreshTokenRepositoryPort;
import com.saudefacil.domain.port.out.whatsapp.WhatsAppConversationRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Removes what belongs to a closed account and is not part of the clinical record. Appointments,
 * medical records, vaccines, notes, prescriptions and exams are kept because of legal retention.
 * Must run before the user is anonymized, while the phone and avatar are still known.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccountDataEraser {

    private final RefreshTokenRepositoryPort refreshTokens;
    private final PasswordResetTokenRepositoryPort passwordResetTokens;
    private final MagicLinkTokenRepositoryPort magicLinkTokens;
    private final WhatsAppConversationRepositoryPort conversations;
    private final StoragePort storage;

    public void erase(User user) {
        refreshTokens.deleteByUserId(user.getId());
        passwordResetTokens.deleteByUserId(user.getId());
        magicLinkTokens.deleteByUserId(user.getId());
        if (user.getPhone() != null && !user.getPhone().isBlank()) {
            conversations.deleteByPhoneNumber(PhoneNumberUtils.toE164(user.getPhone()));
        }
        if (user.getImageId() != null) {
            removeFile(user.getImageId(), true);
        }
        user.setAddress(null);
        if (user.getPatientProfile() != null) {
            erasePatientData(user.getPatientProfile());
        }
        if (user.getProfessionalProfile() != null) {
            user.getProfessionalProfile().withdrawPublicProfile();
        }
    }

    private void erasePatientData(PatientProfile profile) {
        profile.setOccupation(null);
        profile.getEmergencyContacts().clear();
        // "OTHER" documents may be clinical, so only identity and insurance ones are removed.
        profile.getDocuments().removeIf(this::removeIdentityDocument);
    }

    private boolean removeIdentityDocument(PatientDocument document) {
        if (document.getDocumentType() == DocumentType.OTHER) {
            return false;
        }
        String key = storage.keyOf(document.getFileUrl());
        if (key != null) {
            removeFile(key, false);
        }
        return true;
    }

    // An unavailable storage must not stop the account from being closed.
    private void removeFile(String key, boolean publicFile) {
        try {
            if (publicFile) {
                storage.deletePublic(key);
            } else {
                storage.delete(key);
            }
        } catch (RuntimeException e) {
            log.error("[AccountDataEraser] File left in storage, remove manually: {}", key, e);
        }
    }
}
