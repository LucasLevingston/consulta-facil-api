package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.application.port.in.professional.profile.SearchProfessionalsBySpecialtyUseCase;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SearchProfessionalsBySpecialtyService implements SearchProfessionalsBySpecialtyUseCase {

    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final ProfessionalProfileMapper mapper;

    @Override
    public Page<ProfessionalResponseDTO> execute(String specialty, Pageable pageable) {
        try {
            Specialty specialtyEnum = Specialty.valueOf(specialty.toUpperCase());
            return professionalProfileRepository
                    .findBySpecialtyAndStatus(specialtyEnum, ProfessionalProfileStatus.ACTIVE, pageable)
                    .map(mapper::toResponseDTO);
        } catch (IllegalArgumentException e) {
            return Page.empty(pageable);
        }
    }
}
