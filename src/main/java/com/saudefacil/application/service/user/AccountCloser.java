package com.saudefacil.application.service.user;

import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.StoragePort;
import com.saudefacil.domain.port.out.insurance.PatientInsuranceRepositoryPort;
import com.saudefacil.domain.port.out.auth.MagicLinkTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.PasswordResetTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.RefreshTokenRepositoryPort;
import com.saudefacil.domain.port.out.whatsapp.WhatsAppConversationRepositoryPort;
import com.saudefacil.application.service.whatsapp.PhoneNumberUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Closes an account without removing records. Only sessions, access tokens and the profile photo are
 * deleted. When there are clinical records, the identification linked to them is kept too (LGPD
 * art. 16, I; Lei 13.787/2018 requires at least 20 years); otherwise the account is anonymized, its
 * address and emergency contacts are removed and its health insurance data is blanked.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccountCloser {

    private final RefreshTokenRepositoryPort refreshTokens;
    private final PasswordResetTokenRepositoryPort passwordResetTokens;
    private final MagicLinkTokenRepositoryPort magicLinkTokens;
    private final StoragePort storage;
    private final ClinicalRecordsChecker clinicalRecords;
    private final WhatsAppConversationRepositoryPort whatsAppConversations;
    private final PatientInsuranceRepositoryPort patientInsurances;

    public void close(User user) {
        refreshTokens.deleteByUserId(user.getId());
        passwordResetTokens.deleteByUserId(user.getId());
        magicLinkTokens.deleteByUserId(user.getId());
        removePhoto(user);
        detachWhatsAppHistory(user);
        if (user.getProfessionalProfile() != null) {
            user.getProfessionalProfile().withdrawFromSearch();
        }
        user.setPassword(null);
        user.setGoogleId(null);
        user.setEmailNotificationsEnabled(false);
        user.setWhatsappNotificationsEnabled(false);
        user.setDeletedAt(LocalDateTime.now());
        if (!clinicalRecords.hasRecords(user)) {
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

    // Phone numbers get new holders: the stored history stays, but no longer answers to the number.
    private void detachWhatsAppHistory(User user) {
        if (user.getPhone() == null || user.getPhone().isBlank()) {
            return;
        }
        String suffix = ":" + user.getId().substring(0, Math.min(8, user.getId().length()));
        for (String number : whatsAppNumbers(user.getPhone())) {
            whatsAppConversations.findByPhoneNumber(number).ifPresent(conversation -> {
                conversation.setPhoneNumber("closed:" + number + suffix);
                whatsAppConversations.save(conversation);
            });
        }
    }

    // The provider sends E.164, at times without the ninth digit of Brazilian mobile numbers.
    private Set<String> whatsAppNumbers(String phone) {
        Set<String> numbers = new LinkedHashSet<>();
        for (String form : PhoneNumberUtils.storedForms(phone)) {
            if (!form.startsWith("+")) {
                continue;
            }
            numbers.add(form);
            if (form.startsWith("+55") && form.length() == 14 && form.charAt(5) == '9') {
                numbers.add(form.substring(0, 5) + form.substring(6));
            }
        }
        return numbers;
    }

    private void anonymize(User user) {
        user.setName("Usuário Removido");
        user.setEmail("deleted-" + user.getId() + "@removed.saudefacil.invalid");
        user.setCpf(null);
        user.setWalkInCpf(null);
        user.setPhone(null);
        user.setBirthDate(null);
        user.setGender(null);
        user.setAddress(null);
        removeEmergencyContacts(user);
        anonymizeInsurances(user);
    }

    // Emergency contacts are personal data of people who are not the account holder.
    private void removeEmergencyContacts(User user) {
        if (user.getPatientProfile() != null) {
            user.getPatientProfile().getEmergencyContacts().clear();
        }
    }

    // Insurance rows may be keyed by the account or by the patient profile. The plan is kept, the holder's data is blanked.
    private void anonymizeInsurances(User user) {
        String profileId = user.getPatientProfile() != null ? user.getPatientProfile().getId() : null;
        Stream.of(user.getId(), profileId)
                .filter(Objects::nonNull)
                .flatMap(id -> patientInsurances.findByPatientId(id).stream())
                .forEach(insurance -> {
                    insurance.setHolderName("Usuário Removido");
                    insurance.setMemberNumber("REMOVIDO");
                    insurance.setValidUntil(null);
                    patientInsurances.save(insurance);
                });
    }
}
