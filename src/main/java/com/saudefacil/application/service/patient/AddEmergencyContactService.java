package com.saudefacil.application.service.patient;

import com.saudefacil.api.dto.patient.EmergencyContactDTO;
import com.saudefacil.application.port.in.patient.AddEmergencyContactUseCase;
import com.saudefacil.domain.entity.EmergencyContact;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.port.out.patient.EmergencyContactRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AddEmergencyContactService implements AddEmergencyContactUseCase {

    private final PatientProfileFinder profileFinder;
    private final EmergencyContactRepositoryPort emergencyContactRepository;
    private final EmergencyContactMapper mapper;

    @Override
    @Transactional
    public EmergencyContactDTO execute(String userId, EmergencyContactDTO dto) {
        PatientProfile profile = profileFinder.findOrThrow(userId);
        EmergencyContact contact = EmergencyContact.builder()
                .name(dto.name())
                .phone(dto.phone())
                .email(dto.email())
                .relationship(dto.relationship())
                .patientProfile(profile)
                .build();
        return mapper.toDTO(emergencyContactRepository.save(contact));
    }
}
