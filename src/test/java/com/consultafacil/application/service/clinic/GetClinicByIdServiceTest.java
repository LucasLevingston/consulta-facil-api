package com.consultafacil.application.service.clinic;

import com.consultafacil.api.dto.clinic.ClinicResponseDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Clinic;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.clinic.ClinicRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetClinicByIdServiceTest {

    @Mock
    ClinicRepositoryPort clinicRepository;

    @Mock
    ClinicMapper clinicMapper;

    GetClinicByIdService service;
    User owner;
    Clinic clinic;

    @BeforeEach
    void setUp() {
        service = new GetClinicByIdService(clinicRepository, clinicMapper);

        owner = User.builder()
                .id("user-1")
                .name("Dr. Silva")
                .email("silva@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        clinic = Clinic.builder()
                .id("clinic-1")
                .name("Clinic Silva")
                .description("A great clinic")
                .phone("11999999999")
                .address("Rua A, 123")
                .city("São Paulo")
                .state("SP")
                .zipCode("01310100")
                .latitude(-23.5505)
                .longitude(-46.6333)
                .imageUrl("http://example.com/clinic.jpg")
                .owner(owner)
                .status("ACTIVE")
                .build();
    }

    @Test
    void execute_validClinicId_returnsClinicResponseDTO() {
        ClinicResponseDTO responseDTO = ClinicResponseDTO.builder()
                .id("clinic-1")
                .name("Clinic Silva")
                .description("A great clinic")
                .phone("11999999999")
                .address("Rua A, 123")
                .city("São Paulo")
                .state("SP")
                .zipCode("01310100")
                .latitude(-23.5505)
                .longitude(-46.6333)
                .imageUrl("http://example.com/clinic.jpg")
                .status("ACTIVE")
                .ownerId("user-1")
                .ownerName("Dr. Silva")
                .build();

        when(clinicRepository.findByIdWithMembers("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicMapper.toResponseDTO(clinic)).thenReturn(responseDTO);

        ClinicResponseDTO result = service.execute("clinic-1");

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("clinic-1");
        assertThat(result.getName()).isEqualTo("Clinic Silva");
        assertThat(result.getDescription()).isEqualTo("A great clinic");
        assertThat(result.getPhone()).isEqualTo("11999999999");
        assertThat(result.getOwnerId()).isEqualTo("user-1");
        assertThat(result.getOwnerName()).isEqualTo("Dr. Silva");

        verify(clinicRepository).findByIdWithMembers("clinic-1");
        verify(clinicMapper).toResponseDTO(clinic);
    }

    @Test
    void execute_clinicNotFound_throwsResourceNotFoundException() {
        when(clinicRepository.findByIdWithMembers("unknown-clinic")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown-clinic"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Clinic");

        verify(clinicRepository).findByIdWithMembers("unknown-clinic");
    }

    @Test
    void execute_mapsAllClinicFields_toResponseDTO() {
        ClinicResponseDTO responseDTO = ClinicResponseDTO.builder()
                .id("clinic-1")
                .name("Clinic Silva")
                .description("A great clinic")
                .phone("11999999999")
                .address("Rua A, 123")
                .city("São Paulo")
                .state("SP")
                .zipCode("01310100")
                .latitude(-23.5505)
                .longitude(-46.6333)
                .imageUrl("http://example.com/clinic.jpg")
                .status("ACTIVE")
                .ownerId("user-1")
                .ownerName("Dr. Silva")
                .build();

        when(clinicRepository.findByIdWithMembers("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicMapper.toResponseDTO(clinic)).thenReturn(responseDTO);

        ClinicResponseDTO result = service.execute("clinic-1");

        assertThat(result.getAddress()).isEqualTo("Rua A, 123");
        assertThat(result.getCity()).isEqualTo("São Paulo");
        assertThat(result.getState()).isEqualTo("SP");
        assertThat(result.getZipCode()).isEqualTo("01310100");
        assertThat(result.getLatitude()).isEqualTo(-23.5505);
        assertThat(result.getLongitude()).isEqualTo(-46.6333);
    }

    @Test
    void execute_emptyClinicId_throwsResourceNotFoundException() {
        when(clinicRepository.findByIdWithMembers("")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(""))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(clinicRepository).findByIdWithMembers("");
    }
}
