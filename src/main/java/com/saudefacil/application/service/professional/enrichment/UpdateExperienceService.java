package com.saudefacil.application.service.professional.enrichment;
import com.saudefacil.application.service.professional.profile.ProfessionalChildOwnershipGuard;
import com.saudefacil.application.service.professional.profile.ProfessionalProfileByIdFinder;
import com.saudefacil.application.service.professional.profile.ProfessionalProfileByUserIdFinder;
import com.saudefacil.application.service.professional.profile.ProfessionalProfileMapper;

import com.saudefacil.api.dto.professional.ProfessionalExperienceDTO;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.application.port.in.professional.enrichment.UpdateExperienceUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.ProfessionalExperience;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.port.out.professional.enrichment.ProfessionalExperienceRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateExperienceService implements UpdateExperienceUseCase {

    private final ProfessionalProfileByUserIdFinder profileByUserIdFinder;
    private final ProfessionalProfileByIdFinder profileByIdFinder;
    private final ProfessionalExperienceRepositoryPort experienceRepository;
    private final ProfessionalChildOwnershipGuard ownershipGuard;
    private final ProfessionalProfileMapper mapper;

    @Override
    @CacheEvict(value = "professional-profile", allEntries = true)
    @Transactional
    public ProfessionalResponseDTO execute(String userId, String experienceId, ProfessionalExperienceDTO dto) {
        ProfessionalProfile profile = profileByUserIdFinder.findOrThrow(userId);
        ProfessionalExperience experience = experienceRepository.findById(experienceId)
                .orElseThrow(() -> new ResourceNotFoundException("Experience", experienceId));
        ownershipGuard.assertOwnedBy(experience.getProfessionalProfile().getId(), profile.getId());
        experience.setPosition(dto.position());
        experience.setInstitution(dto.institution());
        experience.setStartYear(dto.startYear());
        experience.setEndYear(dto.endYear());
        experience.setDescription(dto.description());
        experienceRepository.save(experience);
        return mapper.toResponseDTO(profileByIdFinder.findOrThrow(profile.getId()));
    }
}
