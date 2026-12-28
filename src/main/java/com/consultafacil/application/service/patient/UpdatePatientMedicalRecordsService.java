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

    private void applyUpdates(MedicalRecord medicalRecord, Map<String, Object> updates) {
        if (updates.containsKey("allergies")) {
            medicalRecord.setAllergies(text(updates, "allergies"));
        }
        if (updates.containsKey("currentMedication")) {
            medicalRecord.setCurrentMedication(text(updates, "currentMedication"));
        }
        if (updates.containsKey("familyMedicalHistory")) {
            medicalRecord.setFamilyMedicalHistory(text(updates, "familyMedicalHistory"));
        }
        if (updates.containsKey("pastMedicalHistory")) {
            medicalRecord.setPastMedicalHistory(text(updates, "pastMedicalHistory"));
        }
        if (updates.containsKey("privacyConsent")) {
            medicalRecord.setPrivacyConsent(typed(updates, "privacyConsent", Boolean.class));
        }
        if (updates.containsKey("treatmentConsent")) {
            medicalRecord.setTreatmentConsent(typed(updates, "treatmentConsent", Boolean.class));
        }
        if (updates.containsKey("disclosureConsent")) {
            medicalRecord.setDisclosureConsent(typed(updates, "disclosureConsent", Boolean.class));
        }
        if (updates.containsKey("bloodType") && updates.get("bloodType") != null) {
            medicalRecord.setBloodType(BloodType.valueOf(text(updates, "bloodType")));
        } else if (updates.containsKey("bloodType")) {
            medicalRecord.setBloodType(null);
        }
        if (updates.containsKey("height")) {
            Object h = updates.get("height");
            medicalRecord.setHeight(h != null ? new BigDecimal(h.toString()) : null);
        }
        if (updates.containsKey("weight")) {
            Object w = updates.get("weight");
            medicalRecord.setWeight(w != null ? new BigDecimal(w.toString()) : null);
        }
    }

    private String text(Map<String, Object> updates, String field) {
        return typed(updates, field, String.class);
    }

    private <T> T typed(Map<String, Object> updates, String field, Class<T> type) {
        Object value = updates.get(field);
        if (value != null && !type.isInstance(value)) {
            throw new BadRequestException("Invalid value for " + field);
        }
        return type.cast(value);
    }
}
