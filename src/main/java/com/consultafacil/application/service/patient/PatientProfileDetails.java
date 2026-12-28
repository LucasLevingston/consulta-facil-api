package com.consultafacil.application.service.patient;

import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.domain.entity.Address;
import com.consultafacil.domain.entity.EmergencyContact;
import com.consultafacil.domain.entity.MedicalRecord;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.EmergencyContactRelationship;
import com.consultafacil.domain.enums.Gender;
import com.consultafacil.domain.port.out.patient.EmergencyContactRepositoryPort;
import com.consultafacil.domain.port.out.patient.MedicalRecordRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Parts of the patient profile that live outside {@code patient_profiles}: user data, address,
 * primary emergency contact and the medical data typed on the registration form.
 * Only the keys sent with a non-blank value are changed.
 */
@Component
@RequiredArgsConstructor
public class PatientProfileDetails {

    private final UserRepositoryPort userRepository;
    private final EmergencyContactRepositoryPort emergencyContactRepository;
    private final MedicalRecordRepositoryPort medicalRecordRepository;

    public void apply(PatientProfile profile, Map<String, Object> updates) {
        applyUserData(profile.getUser(), updates);
        applyEmergencyContact(profile, updates);
        applyMedicalData(profile, updates);
    }

    /** Own-profile fields that are not part of the profile shown to other users. */
    public void addOwnFields(PatientProfile profile, Map<String, Object> response) {
        Address address = profile.getUser().getAddress();
        response.put("address", address == null ? null : address.getStreet());
        Optional<EmergencyContact> contact = primaryContact(profile);
        response.put("emergencyContactName", contact.map(EmergencyContact::getName).orElse(null));
        response.put("emergencyContactNumber", contact.map(EmergencyContact::getPhone).orElse(null));
    }

    private void applyUserData(User user, Map<String, Object> updates) {
        text(updates, "name").ifPresent(user::setName);
        text(updates, "phone").ifPresent(user::setPhone);
        text(updates, "birthDate").ifPresent(value -> user.setBirthDate(parseDate(value)));
        text(updates, "gender").ifPresent(value -> user.setGender(parseGender(value)));
        text(updates, "cpf").ifPresent(value -> applyCpf(user, value.replaceAll("\\D", "")));
        text(updates, "address").ifPresent(value -> applyAddress(user, value));
        userRepository.save(user);
    }

    private void applyCpf(User user, String cpf) {
        if (cpf.equals(user.getCpf())) {
            return;
        }
        if (cpf.length() != 11 || userRepository.existsByCpf(cpf)) {
            throw new BadRequestException("CPF is invalid or already in use");
        }
        user.setCpf(cpf);
    }

    private void applyAddress(User user, String street) {
        Address address = user.getAddress();
        if (address == null) {
            address = Address.builder().user(user).build();
            user.setAddress(address);
        }
        address.setStreet(street);
    }

    private void applyEmergencyContact(PatientProfile profile, Map<String, Object> updates) {
        Optional<String> name = text(updates, "emergencyContactName");
        Optional<String> phone = text(updates, "emergencyContactNumber");
        if (name.isEmpty() && phone.isEmpty()) {
            return;
        }
        Optional<EmergencyContact> existing = primaryContact(profile);
        if (existing.isEmpty() && (name.isEmpty() || phone.isEmpty())) {
            return;
        }
        EmergencyContact contact = existing.orElseGet(() -> EmergencyContact.builder()
                .patientProfile(profile)
                .relationship(EmergencyContactRelationship.OTHER)
                .build());
        name.ifPresent(contact::setName);
        phone.ifPresent(contact::setPhone);
        emergencyContactRepository.save(contact);
    }

    private void applyMedicalData(PatientProfile profile, Map<String, Object> updates) {
        MedicalRecord record = Optional.ofNullable(profile.getMedicalRecord())
                .orElseGet(() -> MedicalRecord.builder().patientProfile(profile).build());
        boolean changed = set(updates, "allergies", record::setAllergies)
                | set(updates, "currentMedication", record::setCurrentMedication)
                | set(updates, "familyMedicalHistory", record::setFamilyMedicalHistory)
                | set(updates, "pastMedicalHistory", record::setPastMedicalHistory)
                | consent(updates, "privacyConsent", record::setPrivacyConsent)
                | consent(updates, "treatmentConsent", record::setTreatmentConsent)
                | consent(updates, "disclosureConsent", record::setDisclosureConsent);
        if (changed) {
            profile.setMedicalRecord(medicalRecordRepository.save(record));
        }
    }

    private Optional<EmergencyContact> primaryContact(PatientProfile profile) {
        List<EmergencyContact> contacts = emergencyContactRepository.findByPatientProfileId(profile.getId());
        return contacts.stream().findFirst();
    }

    private static boolean set(Map<String, Object> updates, String key, Consumer<String> setter) {
        Optional<String> value = text(updates, key);
        value.ifPresent(setter);
        return value.isPresent();
    }

    private static boolean consent(Map<String, Object> updates, String key, Consumer<Boolean> setter) {
        Object value = updates.get(key);
        if (value == null) {
            return false;
        }
        if (!(value instanceof Boolean accepted)) {
            throw new BadRequestException(key + " must be true or false");
        }
        setter.accept(accepted);
        return true;
    }

    private static Optional<String> text(Map<String, Object> updates, String key) {
        Object value = updates.get(key);
        if (value != null && !(value instanceof String)) {
            throw new BadRequestException(key + " must be a text value");
        }
        return Optional.ofNullable((String) value).filter(content -> !content.isBlank());
    }

    private static LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value.length() > 10 ? value.substring(0, 10) : value);
        } catch (DateTimeParseException e) {
            throw new BadRequestException("birthDate must be a date (yyyy-MM-dd)");
        }
    }

    private static Gender parseGender(String value) {
        try {
            return Gender.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("gender must be MALE, FEMALE or OTHER");
        }
    }
}
