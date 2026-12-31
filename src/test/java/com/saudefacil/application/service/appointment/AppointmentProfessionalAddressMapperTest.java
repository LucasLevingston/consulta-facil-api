package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.ProfessionalAddressDTO;
import com.saudefacil.domain.entity.ProfessionalProfile;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AppointmentProfessionalAddressMapperTest {

    private final AppointmentProfessionalAddressMapper mapper = new AppointmentProfessionalAddressMapper();

    @Test
    void toDTO_copiesEveryAddressField() {
        ProfessionalProfile profile = new ProfessionalProfile();
        profile.setAddress("Rua das Flores");
        profile.setStreetNumber("100");
        profile.setComplement("Sala 2");
        profile.setNeighborhood("Centro");
        profile.setZipCode("58700000");
        profile.setCity("Patos");
        profile.setState("PB");

        ProfessionalAddressDTO dto = mapper.toDTO(profile);

        assertThat(dto.getAddress()).isEqualTo("Rua das Flores");
        assertThat(dto.getStreetNumber()).isEqualTo("100");
        assertThat(dto.getComplement()).isEqualTo("Sala 2");
        assertThat(dto.getNeighborhood()).isEqualTo("Centro");
        assertThat(dto.getZipCode()).isEqualTo("58700000");
        assertThat(dto.getCity()).isEqualTo("Patos");
        assertThat(dto.getState()).isEqualTo("PB");
    }
}
