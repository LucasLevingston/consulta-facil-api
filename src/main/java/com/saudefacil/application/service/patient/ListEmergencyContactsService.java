package com.saudefacil.application.service.patient;

import com.saudefacil.api.dto.patient.EmergencyContactDTO;
import com.saudefacil.application.port.in.patient.ListEmergencyContactsUseCase;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.port.out.patient.EmergencyContactRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListEmergencyContactsService implements ListEmergencyContactsUseCase {

    private final PatientProfileFinder profileFinder;
    private final EmergencyContactRepositoryPort emergencyContactRepository;
    private final EmergencyContactMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<EmergencyContactDTO> execute(String userId) {
        PatientProfile profile = profileFinder.findOrThrow(userId);
        return emergencyContactRepository.findByPatientProfileId(profile.getId())
                .stream().map(mapper::toDTO).toList();
    }
}
