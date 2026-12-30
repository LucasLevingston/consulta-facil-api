package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalCertificateDTO;
import com.saudefacil.api.dto.professional.ProfessionalEducationDTO;
import com.saudefacil.api.dto.professional.ProfessionalExperienceDTO;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.ProfessionalProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ProfessionalProfileMapper {

    private final ProfessionalRatingCalculator ratingCalculator;
    private final ProfessionalConsultationCountCalculator consultationCountCalculator;

    /** Owner and admin responses: includes the professional's personal contact data. */
    public ProfessionalResponseDTO toResponseDTO(ProfessionalProfile profile) {
        return base(profile)
                .email(profile.getUser().getEmail())
                .phone(profile.getUser().getPhone())
                .build();
    }

    /** Public responses (listing, search, nearby, public page): no e-mail or phone. */
    public ProfessionalResponseDTO toPublicResponseDTO(ProfessionalProfile profile) {
        return base(profile).build();
    }

    private ProfessionalResponseDTO.ProfessionalResponseDTOBuilder base(ProfessionalProfile profile) {
        Clinic clinic = profile.getClinicMemberships().stream()
                .findFirst()
                .map(m -> m.getClinic())
                .orElse(null);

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
                .address(profile.getAddress())
                .latitude(profile.getLatitude())
                .longitude(profile.getLongitude())
                .clinicId(clinic != null ? clinic.getId() : null)
                .clinicName(clinic != null ? clinic.getName() : null)
                .consultationPrice(profile.getConsultationPrice())
                .acceptedPaymentMethods(new HashSet<>(profile.getAcceptedPaymentMethods()))
                .paymentTiming(profile.getPaymentTiming())
                .instagramUrl(profile.getInstagramUrl())
                .linkedinUrl(profile.getLinkedinUrl())
                .websiteUrl(profile.getWebsiteUrl())
                .facebookUrl(profile.getFacebookUrl())
                .bio(profile.getBio())
                .councilType(profile.getCouncilType() != null ? profile.getCouncilType().name() : null)
                .councilState(profile.getCouncilState())
                .zipCode(profile.getZipCode())
                .neighborhood(profile.getNeighborhood())
                .streetNumber(profile.getStreetNumber())
                .complement(profile.getComplement())
                .education(profile.getEducation().stream()
                        .map(e -> new ProfessionalEducationDTO(e.getId(), e.getDegree(), e.getInstitution(), e.getFieldOfStudy(), e.getGraduationYear()))
                        .collect(Collectors.toList()))
                .experience(profile.getExperience().stream()
                        .map(e -> new ProfessionalExperienceDTO(e.getId(), e.getPosition(), e.getInstitution(), e.getStartYear(), e.getEndYear(), e.getDescription()))
                        .collect(Collectors.toList()))
                .certificates(profile.getCertificates().stream()
                        .map(c -> new ProfessionalCertificateDTO(c.getId(), c.getTitle(), c.getIssuingOrganization(), c.getIssueYear(), c.getCertificateUrl()))
                        .collect(Collectors.toList()));
    }
}
