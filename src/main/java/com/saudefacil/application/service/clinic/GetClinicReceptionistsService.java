package com.saudefacil.application.service.clinic;

import com.saudefacil.api.dto.receptionist.ReceptionistResponseDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.saudefacil.application.port.in.clinic.GetClinicReceptionistsUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GetClinicReceptionistsService implements GetClinicReceptionistsUseCase {

    private final ClinicRepositoryPort clinicRepository;
    private final ClinicReceptionistRepositoryPort clinicReceptionistRepository;

    @Transactional(readOnly = true)
    public List<ReceptionistResponseDTO> execute(String clinicId, String requestingUserId) {
        Clinic clinic = clinicRepository.findById(clinicId)
                .orElseThrow(() -> new ResourceNotFoundException("Clinic", clinicId));

        if (!clinic.getOwner().getId().equals(requestingUserId)) {
            throw new BadRequestException("Only clinic owner can view receptionists");
        }

        // Soft-deleted accounts stay registered (rows are kept) but are not listed.
        return clinicReceptionistRepository.findByClinicId(clinicId).stream()
                .filter(r -> r.getUser().getDeletedAt() == null)
                .map(r -> ReceptionistResponseDTO.builder()
                        .id(r.getId())
                        .userId(r.getUser().getId())
                        .name(r.getUser().getName())
                        .email(r.getUser().getEmail())
                        .createdAt(r.getCreatedAt())
                        .build())
                .toList();
    }
}
