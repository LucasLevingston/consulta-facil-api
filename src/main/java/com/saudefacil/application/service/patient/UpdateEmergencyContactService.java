package com.saudefacil.application.service.patient;

import com.saudefacil.api.dto.patient.EmergencyContactDTO;
import com.saudefacil.application.port.in.patient.UpdateEmergencyContactUseCase;
import com.saudefacil.domain.entity.EmergencyContact;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.port.out.patient.EmergencyContactRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateEmergencyContactService implements UpdateEmergencyContactUseCase {

    private final PatientProfileFinder profileFinder;
    private final EmergencyContactFinder contactFinder;
    private final PatientOwnershipGuard ownershipGuard;
    private final EmergencyContactRepositoryPort emergencyContactRepository;
    private final EmergencyContactMapper mapper;

    @Override
    @Transactional
    public EmergencyContactDTO execute(String userId, String contactId, EmergencyContactDTO dto) {
        PatientProfile profile = profileFinder.findOrThrow(userId);
        EmergencyContact contact = contactFinder.findOrThrow(contactId);
        ownershipGuard.assertOwnership(contact.getPatientProfile().getId(), profile.getId());
        contact.setName(dto.name());
        contact.setPhone(dto.phone());
        contact.setEmail(dto.email());
        contact.setRelationship(dto.relationship());
        return mapper.toDTO(emergencyContactRepository.save(contact));
    }
}
