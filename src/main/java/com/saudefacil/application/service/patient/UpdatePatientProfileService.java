package com.saudefacil.application.service.patient;

import com.saudefacil.application.port.in.patient.UpdatePatientProfileUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class UpdatePatientProfileService implements UpdatePatientProfileUseCase {

    private final PatientProfileRepositoryPort patientProfileRepository;
    private final PatientProfileMapper mapper;
    private final PatientProfileDetails details;
    private final OwnPatientProfileFields ownFields;

    @Override
    @Transactional
    public Map<String, Object> execute(String userId, Map<String, Object> updates) {
        PatientProfile patientProfile = patientProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found for user: " + userId));

        PatientUpdatesUtils.text(updates, "occupation").ifPresent(patientProfile::setOccupation);

        details.apply(patientProfile, updates);

        PatientProfile updated = patientProfileRepository.save(patientProfile);
        User user = updated.getUser();

        return ownFields.addTo(updated, mapper.toResponseMap(user, updated));
    }
}
