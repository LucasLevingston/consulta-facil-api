package com.saudefacil.application.service.patient;

import com.saudefacil.application.port.in.patient.UpdatePatientMedicalRecordsUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.MedicalRecord;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.enums.BloodType;
import com.saudefacil.domain.port.out.patient.MedicalRecordRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UpdatePatientMedicalRecordsService implements UpdatePatientMedicalRecordsUseCase {

    private final PatientProfileRepositoryPort patientProfileRepository;
    private final MedicalRecordRepositoryPort medicalRecordRepository;
    private final MedicalRecordMapper mapper;

    @Override
    @Transactional
    public Map<String, Object> execute(String userId, Map<String, Object> updates) {
        PatientProfile patientProfile = patientProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found for user: " + userId));

        MedicalRecord medicalRecord = patientProfile.getMedicalRecord();
        if (medicalRecord == null) {
            medicalRecord = MedicalRecord.builder().patientProfile(patientProfile).build();
        }

        applyUpdates(medicalRecord, updates);

        return mapper.toResponseMap(medicalRecordRepository.save(medicalRecord));
    }

    /**
     * A key left out keeps what is stored. A blank value also keeps it, so saving a form never
     * erases data. An explicit null clears the field: bloodType, height, weight and the four text fields.
     */
    private void applyUpdates(MedicalRecord medicalRecord, Map<String, Object> updates) {
        PatientUpdatesUtils.text(updates, "allergies").ifPresent(medicalRecord::setAllergies);
        PatientUpdatesUtils.text(updates, "currentMedication").ifPresent(medicalRecord::setCurrentMedication);
        PatientUpdatesUtils.text(updates, "familyMedicalHistory").ifPresent(medicalRecord::setFamilyMedicalHistory);
        PatientUpdatesUtils.text(updates, "pastMedicalHistory").ifPresent(medicalRecord::setPastMedicalHistory);
        consent(updates, "privacyConsent").ifPresent(medicalRecord::setPrivacyConsent);
        consent(updates, "treatmentConsent").ifPresent(medicalRecord::setTreatmentConsent);
        consent(updates, "disclosureConsent").ifPresent(medicalRecord::setDisclosureConsent);
        PatientUpdatesUtils.text(updates, "bloodType").map(this::bloodType).ifPresent(medicalRecord::setBloodType);
        decimal(updates, "height").ifPresent(medicalRecord::setHeight);
        decimal(updates, "weight").ifPresent(medicalRecord::setWeight);
        if (isExplicitNull(updates, "allergies")) medicalRecord.setAllergies(null);
        if (isExplicitNull(updates, "currentMedication")) medicalRecord.setCurrentMedication(null);
        if (isExplicitNull(updates, "familyMedicalHistory")) medicalRecord.setFamilyMedicalHistory(null);
        if (isExplicitNull(updates, "pastMedicalHistory")) medicalRecord.setPastMedicalHistory(null);
        if (isExplicitNull(updates, "bloodType")) medicalRecord.setBloodType(null);
        if (isExplicitNull(updates, "height")) medicalRecord.setHeight(null);
        if (isExplicitNull(updates, "weight")) medicalRecord.setWeight(null);
    }

    /** The key is present with a null value: the client asks to clear the stored value. */
    private boolean isExplicitNull(Map<String, Object> updates, String field) {
        return updates.containsKey(field) && updates.get(field) == null;
    }

    private Optional<Boolean> consent(Map<String, Object> updates, String field) {
        Object value = updates.get(field);
        if (value != null && !(value instanceof Boolean)) {
            throw new BadRequestException("Invalid value for " + field);
        }
        return Optional.ofNullable((Boolean) value);
    }

    private BloodType bloodType(String value) {
        try {
            return BloodType.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("bloodType must be a valid blood type");
        }
    }

    /** Blank values are ignored; anything that is not a positive number is rejected with 400. */
    private Optional<BigDecimal> decimal(Map<String, Object> updates, String field) {
        Object value = updates.get(field);
        if (value == null) {
            return Optional.empty();
        }
        if (!(value instanceof Number || value instanceof String)) {
            throw new BadRequestException(field + " must be a number");
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            return Optional.empty();
        }
        BigDecimal number;
        try {
            number = new BigDecimal(text);
        } catch (NumberFormatException e) {
            throw new BadRequestException(field + " must be a number");
        }
        if (number.signum() <= 0) {
            throw new BadRequestException(field + " must be greater than zero");
        }
        return Optional.of(number);
    }
}
