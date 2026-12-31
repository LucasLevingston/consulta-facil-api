package com.saudefacil.application.service.patient;

import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.util.CpfValidator;
import com.saudefacil.domain.entity.Address;
import com.saudefacil.domain.entity.EmergencyContact;
import com.saudefacil.domain.entity.MedicalRecord;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.EmergencyContactRelationship;
import com.saudefacil.domain.port.out.patient.EmergencyContactRepositoryPort;
import com.saudefacil.domain.port.out.patient.MedicalRecordRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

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

    private void applyUserData(User user, Map<String, Object> updates) {
        PatientUpdatesUtils.text(updates, "name").ifPresent(user::setName);
        PatientUpdatesUtils.text(updates, "phone").ifPresent(user::setPhone);
        PatientUpdatesUtils.text(updates, "birthDate").ifPresent(value -> user.setBirthDate(PatientUpdatesUtils.date(value)));
        PatientUpdatesUtils.text(updates, "gender").ifPresent(value -> user.setGender(PatientUpdatesUtils.gender(value)));
        PatientUpdatesUtils.text(updates, "cpf").ifPresent(value -> applyCpf(user, value.replaceAll("\\D", "")));
        PatientUpdatesUtils.text(updates, "address").ifPresent(value -> applyAddress(user, value));
        userRepository.save(user);
    }

    private void applyCpf(User user, String cpf) {
        if (cpf.equals(user.getCpf())) {
            return;
        }
        if (!CpfValidator.isValid(cpf) || userRepository.existsByCpf(cpf)) {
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
        Optional<String> name = PatientUpdatesUtils.text(updates, "emergencyContactName");
        Optional<String> phone = PatientUpdatesUtils.text(updates, "emergencyContactNumber");
        if (name.isEmpty() && phone.isEmpty()) {
            return;
        }
        Optional<EmergencyContact> existing =
                emergencyContactRepository.findByPatientProfileId(profile.getId()).stream().findFirst();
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

    private boolean set(Map<String, Object> updates, String key, Consumer<String> setter) {
        Optional<String> value = PatientUpdatesUtils.text(updates, key);
        value.ifPresent(setter);
        return value.isPresent();
    }

    private boolean consent(Map<String, Object> updates, String key, Consumer<Boolean> setter) {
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
}
