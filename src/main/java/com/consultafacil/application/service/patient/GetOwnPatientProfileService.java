package com.consultafacil.application.service.patient;

import com.consultafacil.application.port.in.patient.GetOwnPatientProfileUseCase;
import com.consultafacil.application.port.in.patient.GetPatientProfileUseCase;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class GetOwnPatientProfileService implements GetOwnPatientProfileUseCase {

    private final GetPatientProfileUseCase getPatientProfile;
    private final PatientProfileRepositoryPort patientProfileRepository;
    private final OwnPatientProfileFields ownFields;

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> execute(String userId) {
        Map<String, Object> publicFields = getPatientProfile.execute(userId);
        PatientProfile profile = patientProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found for user: " + userId));
        return ownFields.addTo(profile, publicFields);
    }
}
