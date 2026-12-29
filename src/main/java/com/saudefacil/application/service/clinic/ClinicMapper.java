package com.saudefacil.application.service.clinic;

import com.saudefacil.api.dto.clinic.ClinicMemberDTO;
import com.saudefacil.api.dto.clinic.ClinicResponseDTO;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ClinicMapper {

    public ClinicResponseDTO toResponseDTO(Clinic clinic) {
        List<ClinicMemberDTO> members = clinic.getMembers().stream()
                .filter(m -> isListed(m.getProfessionalProfile()))
                .map(m -> ClinicMemberDTO.builder()
                        .professionalProfileId(m.getProfessionalProfile().getId())
                        .professionalName(m.getProfessionalProfile().getUser().getName())
                        .specialty(m.getProfessionalProfile().getSpecialty() != null ? m.getProfessionalProfile().getSpecialty().name() : null)
                        .imageUrl(m.getProfessionalProfile().getUser().getImageUrl())
                        .role(m.getRole())
                        .build())
                .toList();

        return ClinicResponseDTO.builder()
                .id(clinic.getId())
                .name(clinic.getName())
                .description(clinic.getDescription())
                .phone(clinic.getPhone())
                .address(clinic.getAddress())
                .city(clinic.getCity())
                .state(clinic.getState())
                .zipCode(clinic.getZipCode())
                .latitude(clinic.getLatitude())
                .longitude(clinic.getLongitude())
                .imageUrl(clinic.getImageUrl())
                .status(clinic.getStatus())
                .ownerId(clinic.getOwner().getId())
                .ownerName(clinic.getOwner().getName())
                .members(members)
                .createdAt(clinic.getCreatedAt())
                .build();
    }

    // The clinic page is public: closed accounts and hidden profiles stay registered, but are not shown.
    private boolean isListed(ProfessionalProfile profile) {
        return profile.getStatus() != ProfessionalProfileStatus.REJECTED && profile.getUser().getDeletedAt() == null;
    }
}
