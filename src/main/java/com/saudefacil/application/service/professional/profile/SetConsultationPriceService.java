package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.application.port.in.professional.profile.GetProfessionalByUserIdUseCase;
import com.saudefacil.application.port.in.professional.profile.SetConsultationPriceUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class SetConsultationPriceService implements SetConsultationPriceUseCase {

    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final GetProfessionalByUserIdUseCase getProfessionalByUserId;

    @CacheEvict(value = "professional-profile", allEntries = true)
    @Transactional
    public ProfessionalResponseDTO execute(String userId, BigDecimal price) {
        if (price == null || price.signum() <= 0) {
            throw new BadRequestException("O preço da consulta deve ser maior que zero");
        }

        ProfessionalProfile profile = professionalProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile not found for user: " + userId));

        profile.updateConsultationPrice(price);
        professionalProfileRepository.save(profile);
        return getProfessionalByUserId.execute(userId);
    }
}
