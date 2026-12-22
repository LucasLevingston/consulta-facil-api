package com.consultafacil.application.service.clinic;

import com.consultafacil.api.dto.clinic.ClinicResponseDTO;
import com.consultafacil.api.dto.clinic.CreateClinicDTO;
import com.consultafacil.core.exception.BadRequestException;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateClinicServiceTest {

    @Mock
    ClinicRepositoryPort clinicRepository;

    @Mock
    ClinicMapper clinicMapper;

    UpdateClinicService service;
    User owner;
    User otherUser;
    Clinic clinic;

    @BeforeEach
    void setUp() {
        service = new UpdateClinicService(clinicRepository, clinicMapper);

        owner = User.builder()
                .id("user-owner")
                .name("Dr. Silva")
                .email("silva@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        otherUser = User.builder()
                .id("user-other")
                .name("Dr. Santos")
                .email("santos@example.com")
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
    void execute_validUpdateRequest_updatesClinicSuccessfully() {
        CreateClinicDTO dto = new CreateClinicDTO();
        dto.setName("Updated Clinic");
        dto.setDescription("Updated description");
        dto.setPhone("11988888888");
        dto.setAddress("Rua B, 456");
        dto.setCity("Rio de Janeiro");
        dto.setState("RJ");
        dto.setZipCode("20040020");
        dto.setLatitude(-22.9068);
        dto.setLongitude(-43.1729);
        dto.setImageUrl("http://example.com/new-clinic.jpg");

        ClinicResponseDTO responseDTO = ClinicResponseDTO.builder()
                .id("clinic-1")
                .name("Updated Clinic")
                .description("Updated description")
                .phone("11988888888")
                .address("Rua B, 456")
                .city("Rio de Janeiro")
                .state("RJ")
                .zipCode("20040020")
                .latitude(-22.9068)
                .longitude(-43.1729)
                .imageUrl("http://example.com/new-clinic.jpg")
                .status("ACTIVE")
                .ownerId("user-owner")
                .ownerName("Dr. Silva")
                .build();

        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicRepository.save(any(Clinic.class))).thenReturn(clinic);
        when(clinicMapper.toResponseDTO(clinic)).thenReturn(responseDTO);

        ClinicResponseDTO result = service.execute("clinic-1", "user-owner", dto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("clinic-1");
        assertThat(result.getName()).isEqualTo("Updated Clinic");
        assertThat(result.getDescription()).isEqualTo("Updated description");
        assertThat(result.getPhone()).isEqualTo("11988888888");

        verify(clinicRepository).findById("clinic-1");
        verify(clinicRepository).save(any(Clinic.class));
        verify(clinicMapper).toResponseDTO(clinic);
    }

    @Test
    void execute_clinicNotFound_throwsResourceNotFoundException() {
        CreateClinicDTO dto = new CreateClinicDTO();
        dto.setName("Updated Clinic");
        dto.setDescription("Updated description");
        dto.setPhone("11988888888");

        when(clinicRepository.findById("unknown-clinic")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown-clinic", "user-owner", dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Clinic");

        verify(clinicRepository).findById("unknown-clinic");
    }

    @Test
    void execute_userNotClinicOwner_throwsBadRequestException() {
        CreateClinicDTO dto = new CreateClinicDTO();
        dto.setName("Updated Clinic");
        dto.setDescription("Updated description");
        dto.setPhone("11988888888");

        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));

        assertThatThrownBy(() -> service.execute("clinic-1", "user-other", dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not the owner of this clinic");

        verify(clinicRepository).findById("clinic-1");
    }

    @Test
    void execute_updateWithoutImageUrl_preservesExistingImage() {
        CreateClinicDTO dto = new CreateClinicDTO();
        dto.setName("Updated Clinic");
        dto.setDescription("Updated description");
        dto.setPhone("11988888888");
        dto.setAddress("Rua B, 456");
        dto.setCity("Rio de Janeiro");
        dto.setState("RJ");
        dto.setZipCode("20040020");
        dto.setLatitude(-22.9068);
        dto.setLongitude(-43.1729);
        dto.setImageUrl(null);

        ClinicResponseDTO responseDTO = ClinicResponseDTO.builder()
                .id("clinic-1")
                .name("Updated Clinic")
                .description("Updated description")
                .phone("11988888888")
                .address("Rua B, 456")
                .city("Rio de Janeiro")
                .state("RJ")
                .zipCode("20040020")
                .latitude(-22.9068)
                .longitude(-43.1729)
                .imageUrl("http://example.com/clinic.jpg")
                .status("ACTIVE")
                .ownerId("user-owner")
                .ownerName("Dr. Silva")
                .build();

        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicRepository.save(any(Clinic.class))).thenReturn(clinic);
        when(clinicMapper.toResponseDTO(clinic)).thenReturn(responseDTO);

        ClinicResponseDTO result = service.execute("clinic-1", "user-owner", dto);

        assertThat(result).isNotNull();
        assertThat(result.getImageUrl()).isEqualTo("http://example.com/clinic.jpg");

        verify(clinicRepository).findById("clinic-1");
        verify(clinicRepository).save(any(Clinic.class));
        verify(clinicMapper).toResponseDTO(clinic);
    }

    @Test
    void execute_updateAllFields_successfullyUpdatesAllClinicData() {
        CreateClinicDTO dto = new CreateClinicDTO();
        dto.setName("New Name");
        dto.setDescription("New Description");
        dto.setPhone("1133333333");
        dto.setAddress("Rua C, 789");
        dto.setCity("Brasília");
        dto.setState("DF");
        dto.setZipCode("70040010");
        dto.setLatitude(-15.7942);
        dto.setLongitude(-47.8822);
        dto.setImageUrl("http://example.com/final-clinic.jpg");

        ClinicResponseDTO responseDTO = ClinicResponseDTO.builder()
                .id("clinic-1")
                .name("New Name")
                .description("New Description")
                .phone("1133333333")
                .address("Rua C, 789")
                .city("Brasília")
                .state("DF")
                .zipCode("70040010")
                .latitude(-15.7942)
                .longitude(-47.8822)
                .imageUrl("http://example.com/final-clinic.jpg")
                .status("ACTIVE")
                .ownerId("user-owner")
                .ownerName("Dr. Silva")
                .build();

        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicRepository.save(any(Clinic.class))).thenReturn(clinic);
        when(clinicMapper.toResponseDTO(clinic)).thenReturn(responseDTO);

        ClinicResponseDTO result = service.execute("clinic-1", "user-owner", dto);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("New Name");
        assertThat(result.getCity()).isEqualTo("Brasília");
        assertThat(result.getState()).isEqualTo("DF");

        verify(clinicRepository).findById("clinic-1");
        verify(clinicRepository).save(any(Clinic.class));
        verify(clinicMapper).toResponseDTO(clinic);
    }
}
