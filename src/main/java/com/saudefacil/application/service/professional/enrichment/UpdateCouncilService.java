package com.saudefacil.application.service.professional.enrichment;
import com.saudefacil.application.service.professional.profile.ProfessionalProfileByUserIdFinder;
import com.saudefacil.application.service.professional.profile.ProfessionalProfileMapper;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.api.dto.professional.UpdateCouncilDTO;
import com.saudefacil.application.port.in.professional.enrichment.UpdateCouncilUseCase;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateCouncilService implements UpdateCouncilUseCase {

    private final ProfessionalProfileByUserIdFinder profileFinder;
    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final ProfessionalProfileMapper mapper;

    @Override
    @CacheEvict(value = "professional-profile", allEntries = true)
    @Transactional
    public ProfessionalResponseDTO execute(String userId, UpdateCouncilDTO dto) {
        ProfessionalProfile profile = profileFinder.findOrThrow(userId);
        profile.setCouncilType(dto.councilType());
        profile.setCouncilState(dto.councilState());
        return mapper.toResponseDTO(professionalProfileRepository.save(profile));
    }
}
