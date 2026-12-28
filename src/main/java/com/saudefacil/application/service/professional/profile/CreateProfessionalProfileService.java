package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.CreateProfessionalDTO;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.application.port.in.professional.profile.CreateProfessionalProfileUseCase;
import com.saudefacil.application.port.in.subscription.InitiateProfessionalTrialUseCase;
import com.saudefacil.core.exception.DuplicateResourceException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateProfessionalProfileService implements CreateProfessionalProfileUseCase {

    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final UserRepositoryPort userRepository;
    private final ProfessionalProfileMapper mapper;
    private final InitiateProfessionalTrialUseCase initiateProfessionalTrial;

    @Override
    @Transactional
    public ProfessionalResponseDTO execute(String userId, CreateProfessionalDTO dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        if (professionalProfileRepository.existsByLicenseNumber(dto.getLicenseNumber())) {
            throw new DuplicateResourceException("Professional", "license number", dto.getLicenseNumber());
        }

        ProfessionalProfile profile = ProfessionalProfile.builder()
                .user(user)
                .profession(dto.getProfession())
                .specialty(dto.getSpecialty())
                .licenseNumber(dto.getLicenseNumber())
                .status(ProfessionalProfileStatus.PENDING_REVIEW)
                .build();

        ProfessionalResponseDTO response = mapper.toResponseDTO(professionalProfileRepository.save(profile));
        initiateProfessionalTrial.execute(userId);
        return response;
    }
}
