package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.application.port.in.professional.profile.GetProfessionalsNearbyUseCase;
import com.saudefacil.domain.enums.ProfessionalType;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GetProfessionalsNearbyService implements GetProfessionalsNearbyUseCase {

    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final ProfessionalPublicResponseMapper mapper;

    @Override
    public List<ProfessionalResponseDTO> execute(double lat, double lng, double radiusKm,
                                                   String specialty, String profession) {
        String specParam = resolveEnumName(Specialty.class, specialty);
        String profParam = resolveEnumName(ProfessionalType.class, profession);
        return professionalProfileRepository.findNearby(lat, lng, radiusKm, specParam, profParam)
                .stream().map(mapper::toPublicResponseDTO).toList();
    }

    private <T extends Enum<T>> String resolveEnumName(Class<T> enumClass, String value) {
        if (value == null || value.isBlank()) return "";
        try {
            return Enum.valueOf(enumClass, value.toUpperCase()).name();
        } catch (IllegalArgumentException e) {
            return value;
        }
    }
}
