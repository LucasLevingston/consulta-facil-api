package com.saudefacil.application.service.patient;

import com.saudefacil.application.port.in.patient.DeleteVaccineUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.PatientVaccine;
import com.saudefacil.domain.port.out.patient.PatientVaccineRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DeleteVaccineService implements DeleteVaccineUseCase {

    private final PatientProfileFinder profileFinder;
    private final PatientOwnershipGuard ownershipGuard;
    private final PatientVaccineRepositoryPort vaccineRepository;

    @Override
    @Transactional
    public void execute(String userId, String vaccineId) {
        PatientProfile profile = profileFinder.findOrThrow(userId);
        PatientVaccine vaccine = vaccineRepository.findById(vaccineId)
                .orElseThrow(() -> new ResourceNotFoundException("PatientVaccine", vaccineId));
        ownershipGuard.assertOwnership(vaccine.getPatientProfile().getId(), profile.getId());
        vaccine.archive(LocalDateTime.now());
        vaccineRepository.save(vaccine);
    }
}
