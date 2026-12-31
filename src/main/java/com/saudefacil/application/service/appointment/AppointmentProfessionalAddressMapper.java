package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.ProfessionalAddressDTO;
import com.saudefacil.domain.entity.ProfessionalProfile;
import org.springframework.stereotype.Component;

@Component
public class AppointmentProfessionalAddressMapper {

    public ProfessionalAddressDTO toDTO(ProfessionalProfile profile) {
        return ProfessionalAddressDTO.builder()
                .address(profile.getAddress())
                .streetNumber(profile.getStreetNumber())
                .complement(profile.getComplement())
                .neighborhood(profile.getNeighborhood())
                .zipCode(profile.getZipCode())
                .city(profile.getCity())
                .state(profile.getState())
                .build();
    }
}
