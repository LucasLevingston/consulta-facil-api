package com.saudefacil.application.service.patient;

import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PatientProfileFinder {

    private final PatientProfileRepositoryPort patientProfileRepository;

    public PatientProfile findOrThrow(String userId) {
        return patientProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile", userId));
    }
}
