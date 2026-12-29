package com.saudefacil.application.service.professional.profile;

import com.saudefacil.application.port.in.professional.profile.DeleteProfessionalUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteProfessionalService implements DeleteProfessionalUseCase {

    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final UserRepositoryPort userRepository;

    @Override
    @Caching(evict = {
        @CacheEvict(value = "professional-profile", key = "#professionalId"),
        @CacheEvict(value = "professional-services", allEntries = true)
    })
    @Transactional
    public void execute(String professionalId) {
        ProfessionalProfile profile = findById(professionalId);
        profile.getUser().promote(UserRole.PATIENT);
        userRepository.save(profile.getUser());
        // Appointments, clinical records and the rest of the profile hang from it: it is only hidden.
        profile.withdrawFromSearch();
        professionalProfileRepository.save(profile);
    }

    private ProfessionalProfile findById(String professionalId) {
        return professionalProfileRepository.findById(professionalId)
                .orElseThrow(() -> new ResourceNotFoundException("Professional", professionalId));
    }
}
