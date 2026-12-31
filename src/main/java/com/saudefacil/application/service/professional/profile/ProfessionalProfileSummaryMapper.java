package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.core.util.PublicCoordinates;
import com.saudefacil.domain.entity.ProfessionalProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProfessionalProfileSummaryMapper {

    private final ProfessionalRatingCalculator ratingCalculator;
    private final ProfessionalConsultationCountCalculator consultationCountCalculator;

    public ProfessionalResponseDTO toListSummaryDTO(ProfessionalProfile profile) {
        return ProfessionalResponseDTO.builder()
                .id(profile.getId())
                .userId(profile.getUser().getId())
                .name(profile.getUser().getName())
                .profession(profile.getProfession() != null ? profile.getProfession().name() : null)
                .specialty(profile.getSpecialty() != null ? profile.getSpecialty().name() : null)
                .licenseNumber(profile.getLicenseNumber())
                .imageUrl(profile.getUser().getImageUrl())
                .rating(ratingCalculator.computeRating(profile))
                .consultationCount(consultationCountCalculator.computeConsultationCount(profile))
                .status(profile.getStatus())
                .city(profile.getCity())
                .state(profile.getState())
                .address(null)
                .latitude(PublicCoordinates.round(profile.getLatitude()))
                .longitude(PublicCoordinates.round(profile.getLongitude()))
                .clinicId(null)
                .clinicName(null)
                .consultationPrice(profile.getConsultationPrice())
                .acceptedPaymentMethods(profile.getAcceptedPaymentMethods())
                .paymentTiming(profile.getPaymentTiming())
                .instagramUrl(profile.getInstagramUrl())
                .linkedinUrl(profile.getLinkedinUrl())
                .websiteUrl(profile.getWebsiteUrl())
                .facebookUrl(profile.getFacebookUrl())
                .bio(profile.getBio())
                .councilType(profile.getCouncilType() != null ? profile.getCouncilType().name() : null)
                .councilState(profile.getCouncilState())
                // Public listing (permitAll): street address withheld and coordinates rounded, as in ProfessionalPublicResponseMapper.
                .zipCode(null)
                .neighborhood(profile.getNeighborhood())
                .streetNumber(null)
                .complement(null)
                .build();
    }
}
