package com.consultafacil.application.service.clinic;

import com.consultafacil.api.dto.clinic.ClinicResponseDTO;
import com.consultafacil.domain.entity.Clinic;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.clinic.ClinicRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetAllClinicsServiceTest {

    @Mock
    ClinicRepositoryPort clinicRepository;

    @Mock
    ClinicMapper clinicMapper;

    GetAllClinicsService service;
    User owner;
    Clinic clinic1;
    Clinic clinic2;

    @BeforeEach
    void setUp() {
        service = new GetAllClinicsService(clinicRepository, clinicMapper);

        owner = User.builder()
                .id("user-1")
                .name("Dr. Silva")
                .email("silva@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        clinic1 = Clinic.builder()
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
                .imageUrl("http://example.com/clinic1.jpg")
                .owner(owner)
                .status("ACTIVE")
                .build();

        clinic2 = Clinic.builder()
                .id("clinic-2")
                .name("Clinic Santos")
                .description("Another clinic")
                .phone("11988888888")
                .address("Rua B, 456")
                .city("Santos")
                .state("SP")
                .zipCode("11000000")
                .latitude(-23.9608)
                .longitude(-46.3155)
                .imageUrl("http://example.com/clinic2.jpg")
                .owner(owner)
                .status("ACTIVE")
                .build();
    }

    @Test
    void execute_withActiveClinics_returnsMappedClinics() {
        ClinicResponseDTO dto1 = ClinicResponseDTO.builder()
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
                .imageUrl("http://example.com/clinic1.jpg")
                .status("ACTIVE")
                .ownerId("user-1")
                .ownerName("Dr. Silva")
                .build();

        ClinicResponseDTO dto2 = ClinicResponseDTO.builder()
                .id("clinic-2")
                .name("Clinic Santos")
                .description("Another clinic")
                .phone("11988888888")
                .address("Rua B, 456")
                .city("Santos")
                .state("SP")
                .zipCode("11000000")
                .latitude(-23.9608)
                .longitude(-46.3155)
                .imageUrl("http://example.com/clinic2.jpg")
                .status("ACTIVE")
                .ownerId("user-1")
                .ownerName("Dr. Silva")
                .build();

        when(clinicRepository.findByStatus("ACTIVE")).thenReturn(List.of(clinic1, clinic2));
        when(clinicMapper.toResponseDTO(clinic1)).thenReturn(dto1);
        when(clinicMapper.toResponseDTO(clinic2)).thenReturn(dto2);

        List<ClinicResponseDTO> result = service.execute();

        assertThat(result).isNotNull();
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo("clinic-1");
        assertThat(result.get(0).getName()).isEqualTo("Clinic Silva");
        assertThat(result.get(1).getId()).isEqualTo("clinic-2");
        assertThat(result.get(1).getName()).isEqualTo("Clinic Santos");

        verify(clinicRepository).findByStatus("ACTIVE");
        verify(clinicMapper).toResponseDTO(clinic1);
        verify(clinicMapper).toResponseDTO(clinic2);
    }

    @Test
    void execute_noActiveClinics_returnsEmptyList() {
        when(clinicRepository.findByStatus("ACTIVE")).thenReturn(Collections.emptyList());

        List<ClinicResponseDTO> result = service.execute();

        assertThat(result).isNotNull();
        assertThat(result).isEmpty();

        verify(clinicRepository).findByStatus("ACTIVE");
    }

    @Test
    void execute_returnsMappedFields_correctly() {
        ClinicResponseDTO dto1 = ClinicResponseDTO.builder()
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
                .imageUrl("http://example.com/clinic1.jpg")
                .status("ACTIVE")
                .ownerId("user-1")
                .ownerName("Dr. Silva")
                .build();

        when(clinicRepository.findByStatus("ACTIVE")).thenReturn(List.of(clinic1));
        when(clinicMapper.toResponseDTO(clinic1)).thenReturn(dto1);

        List<ClinicResponseDTO> result = service.execute();

        assertThat(result).hasSize(1);
        ClinicResponseDTO first = result.get(0);
        assertThat(first.getAddress()).isEqualTo("Rua A, 123");
        assertThat(first.getCity()).isEqualTo("São Paulo");
        assertThat(first.getState()).isEqualTo("SP");
        assertThat(first.getZipCode()).isEqualTo("01310100");
        assertThat(first.getLatitude()).isEqualTo(-23.5505);
        assertThat(first.getLongitude()).isEqualTo(-46.6333);
        assertThat(first.getOwnerId()).isEqualTo("user-1");
        assertThat(first.getOwnerName()).isEqualTo("Dr. Silva");
    }
}
