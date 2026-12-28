package com.saudefacil.application.service.billing;
import com.saudefacil.application.service.professional.profile.ProfessionalProfileMapper;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.api.dto.professional.UpdatePaymentSettingsDTO;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.application.port.in.billing.UpdatePaymentSettingsUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdatePaymentSettingsService implements UpdatePaymentSettingsUseCase {

    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final ProfessionalProfileMapper mapper;

    @Transactional
    public ProfessionalResponseDTO execute(String userId, UpdatePaymentSettingsDTO dto) {
        var professional = professionalProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile for user: " + userId));

        professional.setPaymentConfiguration(dto.getAcceptedPaymentMethods(), dto.getPaymentTiming());

        professionalProfileRepository.save(professional);
        return mapper.toResponseDTO(professional);
    }
}
