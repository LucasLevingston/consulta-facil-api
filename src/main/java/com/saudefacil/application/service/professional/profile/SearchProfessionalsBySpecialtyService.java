package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.application.port.in.professional.profile.SearchProfessionalsBySpecialtyUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SearchProfessionalsBySpecialtyService implements SearchProfessionalsBySpecialtyUseCase {

    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final ProfessionalPublicResponseMapper mapper;

    @Override
    public Page<ProfessionalResponseDTO> execute(String specialty, Pageable pageable) {
        if (specialty == null) {
            throw new BadRequestException("specialty is required");
        }
        Optional<Specialty> specialtyEnum = parseSpecialty(specialty);
        if (specialtyEnum.isEmpty()) {
            return Page.empty(pageable);
        }
        return professionalProfileRepository
                .findBySpecialtyAndStatus(specialtyEnum.get(), ProfessionalProfileStatus.ACTIVE, pageable)
                .map(mapper::toPublicResponseDTO);
    }

    private Optional<Specialty> parseSpecialty(String specialty) {
        try {
            return Optional.of(Specialty.valueOf(specialty.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
