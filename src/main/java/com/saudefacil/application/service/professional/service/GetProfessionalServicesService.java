package com.saudefacil.application.service.professional.service;

import com.saudefacil.api.dto.professionalservice.ProfessionalServiceResponseDTO;
import com.saudefacil.domain.port.out.professional.service.ProfessionalServiceRepositoryPort;
import com.saudefacil.application.port.in.professional.service.GetProfessionalServicesUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GetProfessionalServicesService implements GetProfessionalServicesUseCase {

    private final ProfessionalServiceRepositoryPort professionalServiceRepository;

    @Cacheable(value = "professional-services", key = "#professionalId")
    @Transactional(readOnly = true)
    public List<ProfessionalServiceResponseDTO> execute(String professionalId) {
        return professionalServiceRepository.findByProfessionalIdAndActiveTrue(professionalId)
                .stream()
                .map(CreateProfessionalServiceService::toResponseDTO)
                .toList();
    }
}
