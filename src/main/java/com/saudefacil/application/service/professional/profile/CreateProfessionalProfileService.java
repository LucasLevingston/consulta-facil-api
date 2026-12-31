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

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CreateProfessionalProfileService implements CreateProfessionalProfileUseCase {

    static final String LICENSE_TAKEN = "Já existe um cadastro com este número de registro profissional.";
    static final String PENDING = "Já existe uma candidatura em análise para este usuário. Aguarde a decisão da equipe.";
    static final String ALREADY_ACTIVE = "Este usuário já é um profissional aprovado.";

    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final UserRepositoryPort userRepository;
    private final ProfessionalProfileMapper mapper;
    private final InitiateProfessionalTrialUseCase initiateProfessionalTrial;

    @Override
    @Transactional
    public ProfessionalResponseDTO execute(String userId, CreateProfessionalDTO dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        Optional<ProfessionalProfile> existing = professionalProfileRepository.findByUserId(userId);
        if (existing.isPresent()) {
            return submitAgain(existing.get(), dto, userId);
        }

        if (professionalProfileRepository.existsByLicenseNumber(dto.getLicenseNumber())) {
            throw new DuplicateResourceException(LICENSE_TAKEN);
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

    /** Only a rejected application can be sent again; it goes back to review with the new data. */
    private ProfessionalResponseDTO submitAgain(ProfessionalProfile profile, CreateProfessionalDTO dto, String userId) {
        if (profile.getStatus() == ProfessionalProfileStatus.PENDING_REVIEW) {
            throw new DuplicateResourceException(PENDING);
        }
        if (profile.getStatus() == ProfessionalProfileStatus.ACTIVE) {
            throw new DuplicateResourceException(ALREADY_ACTIVE);
        }
        if (professionalProfileRepository.existsByLicenseNumberAndIdNot(dto.getLicenseNumber(), profile.getId())) {
            throw new DuplicateResourceException(LICENSE_TAKEN);
        }

        profile.resubmit(dto.getProfession(), dto.getSpecialty(), dto.getLicenseNumber());
        ProfessionalResponseDTO response = mapper.toResponseDTO(professionalProfileRepository.save(profile));
        // Idempotent: the trial from the first application is kept.
        initiateProfessionalTrial.execute(userId);
        return response;
    }
}
