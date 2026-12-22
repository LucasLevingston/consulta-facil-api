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
class GetMyClinicServiceTest {

    @Mock
    ClinicRepositoryPort clinicRepository;

    @Mock
    ClinicMapper clinicMapper;

    GetMyClinicService service;
    User owner;
    Clinic clinic1;
    Clinic clinic2;

    @BeforeEach
    void setUp() {
        service = new GetMyClinicService(clinicRepository, clinicMapper);

        owner = User.builder()
                .id("user-1")
                .name("Dr. Silva")
                .email("silva@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        clinic1 = Clinic.builder()
                .id("clinic-1")
                .name("Clinic Silva Main")
                .description("Main clinic")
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
                .name("Clinic Silva Branch")
                .description("Branch clinic")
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
    void execute_withUserOwnedClinics_returnsMappedClinics() {
        ClinicResponseDTO dto1 = ClinicResponseDTO.builder()
                .id("clinic-1")
                .name("Clinic Silva Main")
                .description("Main clinic")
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
                .name("Clinic Silva Branch")
                .description("Branch clinic")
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

        when(clinicRepository.findByOwnerId("user-1")).thenReturn(List.of(clinic1, clinic2));
        when(clinicMapper.toResponseDTO(clinic1)).thenReturn(dto1);
        when(clinicMapper.toResponseDTO(clinic2)).thenReturn(dto2);

        List<ClinicResponseDTO> result = service.execute("user-1");

        assertThat(result).isNotNull();
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo("clinic-1");
        assertThat(result.get(0).getName()).isEqualTo("Clinic Silva Main");
        assertThat(result.get(0).getOwnerId()).isEqualTo("user-1");
        assertThat(result.get(1).getId()).isEqualTo("clinic-2");
        assertThat(result.get(1).getName()).isEqualTo("Clinic Silva Branch");
        assertThat(result.get(1).getOwnerId()).isEqualTo("user-1");

        verify(clinicRepository).findByOwnerId("user-1");
        verify(clinicMapper).toResponseDTO(clinic1);
        verify(clinicMapper).toResponseDTO(clinic2);
    }

    @Test
    void execute_userWithNoClinics_returnsEmptyList() {
        when(clinicRepository.findByOwnerId("user-no-clinics")).thenReturn(Collections.emptyList());

        List<ClinicResponseDTO> result = service.execute("user-no-clinics");

        assertThat(result).isNotNull();
        assertThat(result).isEmpty();

        verify(clinicRepository).findByOwnerId("user-no-clinics");
    }

    @Test
    void execute_passesCorrectUserId_toRepository() {
        ClinicResponseDTO dto1 = ClinicResponseDTO.builder()
                .id("clinic-1")
                .name("Clinic Silva Main")
                .description("Main clinic")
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

        when(clinicRepository.findByOwnerId("user-1")).thenReturn(List.of(clinic1));
        when(clinicMapper.toResponseDTO(clinic1)).thenReturn(dto1);

        service.execute("user-1");

        verify(clinicRepository).findByOwnerId("user-1");
    }
}
