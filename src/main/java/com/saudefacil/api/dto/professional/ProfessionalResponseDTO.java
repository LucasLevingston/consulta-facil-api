package com.saudefacil.api.dto.professional;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.saudefacil.domain.enums.PaymentMethod;
import com.saudefacil.domain.enums.PaymentTiming;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProfessionalResponseDTO {
    private String id;
    private String userId;
    private String name;
    // Personal contact: only the professional and admins receive it; public responses omit it.
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String email;
    private String profession;
    private String specialty;
    private String licenseNumber;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String phone;
    private String imageUrl;
    private Double rating;
    private Integer consultationCount;
    private ProfessionalProfileStatus status;
    private String city;
    private String state;
    private String address;
    private Double latitude;
    private Double longitude;
    private String clinicId;
    private String clinicName;
    private BigDecimal consultationPrice;
    private Set<PaymentMethod> acceptedPaymentMethods;
    private PaymentTiming paymentTiming;
    private String instagramUrl;
    private String linkedinUrl;
    private String websiteUrl;
    private String facebookUrl;
    private String bio;
    private String councilType;
    private String councilState;
    private String zipCode;
    private String neighborhood;
    private String streetNumber;
    private String complement;
    private List<ProfessionalEducationDTO> education;
    private List<ProfessionalExperienceDTO> experience;
    private List<ProfessionalCertificateDTO> certificates;
}
