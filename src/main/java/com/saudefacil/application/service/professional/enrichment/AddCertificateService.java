package com.saudefacil.application.service.professional.enrichment;
import com.saudefacil.application.service.professional.profile.ProfessionalProfileByIdFinder;
import com.saudefacil.application.service.professional.profile.ProfessionalProfileByUserIdFinder;
import com.saudefacil.application.service.professional.profile.ProfessionalProfileMapper;

import com.saudefacil.api.dto.professional.ProfessionalCertificateDTO;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.application.port.in.professional.enrichment.AddCertificateUseCase;
import com.saudefacil.domain.entity.ProfessionalCertificate;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.port.out.professional.enrichment.ProfessionalCertificateRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AddCertificateService implements AddCertificateUseCase {

    private final ProfessionalProfileByUserIdFinder profileByUserIdFinder;
    private final ProfessionalProfileByIdFinder profileByIdFinder;
    private final ProfessionalCertificateRepositoryPort certificateRepository;
    private final ProfessionalProfileMapper mapper;

    @Override
    @CacheEvict(value = "professional-profile", allEntries = true)
    @Transactional
    public ProfessionalResponseDTO execute(String userId, ProfessionalCertificateDTO dto) {
        ProfessionalProfile profile = profileByUserIdFinder.findOrThrow(userId);
        ProfessionalCertificate certificate = ProfessionalCertificate.builder()
                .professionalProfile(profile)
                .title(dto.title())
                .issuingOrganization(dto.issuingOrganization())
                .issueYear(dto.issueYear())
                .certificateUrl(dto.certificateUrl())
                .build();
        certificateRepository.save(certificate);
        return mapper.toResponseDTO(profileByIdFinder.findOrThrow(profile.getId()));
    }
}
