package com.saudefacil.application.service.patient;

import com.saudefacil.application.port.in.patient.GetPatientMedicalRecordsUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.MedicalRecord;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class GetPatientMedicalRecordsService implements GetPatientMedicalRecordsUseCase {

    private final PatientProfileRepositoryPort patientProfileRepository;
    private final MedicalRecordMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> execute(String userId) {
        log.debug("Fetching medical records for user: {}", userId);

        PatientProfile patientProfile = patientProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found for user: " + userId));

        MedicalRecord medicalRecord = patientProfile.getMedicalRecord();

        if (medicalRecord == null) {
            return Map.of();
        }

        return mapper.toResponseMap(medicalRecord);
    }
}
