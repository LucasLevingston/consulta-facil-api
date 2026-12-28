package com.saudefacil.application.service.clinic;

import com.saudefacil.api.dto.clinic.ClinicResponseDTO;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.saudefacil.application.port.in.clinic.GetClinicByIdUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetClinicByIdService implements GetClinicByIdUseCase {

    private final ClinicRepositoryPort clinicRepository;
    private final ClinicMapper clinicMapper;

    @Transactional(readOnly = true)
    public ClinicResponseDTO execute(String clinicId) {
        return clinicMapper.toResponseDTO(clinicRepository.findByIdWithMembers(clinicId)
                .orElseThrow(() -> new ResourceNotFoundException("Clinic", clinicId)));
    }
}
