package com.saudefacil.application.service.professional.enrichment;
import com.saudefacil.application.service.professional.profile.ProfessionalProfileByIdFinder;
import com.saudefacil.application.service.professional.profile.ProfessionalProfileByUserIdFinder;
import com.saudefacil.application.service.professional.profile.ProfessionalProfileMapper;

import com.saudefacil.api.dto.professional.ProfessionalEducationDTO;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.application.port.in.professional.enrichment.AddEducationUseCase;
import com.saudefacil.domain.entity.ProfessionalEducation;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.port.out.professional.enrichment.ProfessionalEducationRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AddEducationService implements AddEducationUseCase {

    private final ProfessionalProfileByUserIdFinder profileByUserIdFinder;
    private final ProfessionalProfileByIdFinder profileByIdFinder;
    private final ProfessionalEducationRepositoryPort educationRepository;
    private final ProfessionalProfileMapper mapper;

    @Override
    @CacheEvict(value = "professional-profile", allEntries = true)
    @Transactional
    public ProfessionalResponseDTO execute(String userId, ProfessionalEducationDTO dto) {
        ProfessionalProfile profile = profileByUserIdFinder.findOrThrow(userId);
        ProfessionalEducation education = ProfessionalEducation.builder()
                .professionalProfile(profile)
                .degree(dto.degree())
                .institution(dto.institution())
                .fieldOfStudy(dto.fieldOfStudy())
                .graduationYear(dto.graduationYear())
                .build();
        educationRepository.save(education);
        return mapper.toResponseDTO(profileByIdFinder.findOrThrow(profile.getId()));
    }
}
