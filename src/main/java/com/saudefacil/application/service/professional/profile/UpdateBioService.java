package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.api.dto.professional.UpdateBioDTO;
import com.saudefacil.application.port.in.professional.profile.UpdateBioUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateBioService implements UpdateBioUseCase {

    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final ProfessionalProfileMapper mapper;

    @Override
    @CacheEvict(value = "professional-profile", allEntries = true)
    @Transactional
    public ProfessionalResponseDTO execute(String userId, UpdateBioDTO dto) {
        ProfessionalProfile profile = findByUserId(userId);
        profile.setBio(dto.bio());
        return mapper.toResponseDTO(professionalProfileRepository.save(profile));
    }

    private ProfessionalProfile findByUserId(String userId) {
        return professionalProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Professional", userId));
    }
}
