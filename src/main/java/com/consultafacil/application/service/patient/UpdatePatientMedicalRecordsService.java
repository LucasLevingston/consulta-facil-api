package com.consultafacil.application.service.patient;

import com.consultafacil.application.port.in.patient.UpdatePatientMedicalRecordsUseCase;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.MedicalRecord;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.enums.BloodType;
import com.consultafacil.domain.port.out.patient.MedicalRecordRepositoryPort;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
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

    /** A missing, null or blank value keeps what is stored: saving a form never erases data. */
    private void applyUpdates(MedicalRecord medicalRecord, Map<String, Object> updates) {
        PatientUpdatesUtils.text(updates, "allergies").ifPresent(medicalRecord::setAllergies);
        PatientUpdatesUtils.text(updates, "currentMedication").ifPresent(medicalRecord::setCurrentMedication);
        PatientUpdatesUtils.text(updates, "familyMedicalHistory").ifPresent(medicalRecord::setFamilyMedicalHistory);
        PatientUpdatesUtils.text(updates, "pastMedicalHistory").ifPresent(medicalRecord::setPastMedicalHistory);
        consent(updates, "privacyConsent").ifPresent(medicalRecord::setPrivacyConsent);
        consent(updates, "treatmentConsent").ifPresent(medicalRecord::setTreatmentConsent);
        consent(updates, "disclosureConsent").ifPresent(medicalRecord::setDisclosureConsent);
        PatientUpdatesUtils.text(updates, "bloodType").map(BloodType::valueOf).ifPresent(medicalRecord::setBloodType);
        decimal(updates, "height").ifPresent(medicalRecord::setHeight);
        decimal(updates, "weight").ifPresent(medicalRecord::setWeight);
    }

    private Optional<Boolean> consent(Map<String, Object> updates, String field) {
        Object value = updates.get(field);
        if (value != null && !(value instanceof Boolean)) {
            throw new BadRequestException("Invalid value for " + field);
        }
        return Optional.ofNullable((Boolean) value);
    }

    private Optional<BigDecimal> decimal(Map<String, Object> updates, String field) {
        return Optional.ofNullable(updates.get(field))
                .map(Object::toString)
                .filter(value -> !value.isBlank())
                .map(BigDecimal::new);
    }
}
