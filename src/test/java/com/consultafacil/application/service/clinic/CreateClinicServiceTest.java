package com.consultafacil.application.service.clinic;

import com.consultafacil.api.dto.clinic.ClinicResponseDTO;
import com.consultafacil.api.dto.clinic.CreateClinicDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Clinic;
import com.consultafacil.domain.entity.ClinicMember;
import com.consultafacil.domain.entity.ClinicMemberId;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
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
class CreateClinicServiceTest {

    @Mock
    ClinicRepositoryPort clinicRepository;

    @Mock
    ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Mock
    UserRepositoryPort userRepository;

    @Mock
    ClinicMapper clinicMapper;

    CreateClinicService service;
    User owner;
    ProfessionalProfile professionalProfile;
    Clinic clinic;

    @BeforeEach
    void setUp() {
        service = new CreateClinicService(clinicRepository, professionalProfileRepository, userRepository, clinicMapper);

        owner = User.builder()
                .id("user-1")
                .name("Dr. Silva")
                .email("silva@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        professionalProfile = ProfessionalProfile.builder()
                .id("prof-1")
                .user(owner)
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
    void execute_validInput_createsClinicSuccessfully() {
        CreateClinicDTO dto = new CreateClinicDTO();
        dto.setName("Clinic Silva");
        dto.setDescription("A great clinic");
        dto.setPhone("11999999999");
        dto.setAddress("Rua A, 123");
        dto.setCity("São Paulo");
        dto.setState("SP");
        dto.setZipCode("01310100");
        dto.setLatitude(-23.5505);
        dto.setLongitude(-46.6333);
        dto.setImageUrl("http://example.com/clinic.jpg");

        ClinicResponseDTO responseDTO = ClinicResponseDTO.builder()
                .id("clinic-1")
                .name(dto.getName())
                .description(dto.getDescription())
                .phone(dto.getPhone())
                .address(dto.getAddress())
                .city(dto.getCity())
                .state(dto.getState())
                .zipCode(dto.getZipCode())
                .latitude(dto.getLatitude())
                .longitude(dto.getLongitude())
                .imageUrl(dto.getImageUrl())
                .status("ACTIVE")
                .ownerId("user-1")
                .ownerName("Dr. Silva")
                .build();

        when(userRepository.findById("user-1")).thenReturn(Optional.of(owner));
        when(clinicRepository.save(any(Clinic.class))).thenReturn(clinic);
        when(professionalProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(professionalProfile));
        when(clinicRepository.saveAndFlush(any(Clinic.class))).thenReturn(clinic);
        when(clinicMapper.toResponseDTO(clinic)).thenReturn(responseDTO);

        ClinicResponseDTO result = service.execute("user-1", dto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("clinic-1");
        assertThat(result.getName()).isEqualTo("Clinic Silva");
        assertThat(result.getDescription()).isEqualTo("A great clinic");
        assertThat(result.getPhone()).isEqualTo("11999999999");
        assertThat(result.getCity()).isEqualTo("São Paulo");
        assertThat(result.getOwnerId()).isEqualTo("user-1");

        verify(userRepository).findById("user-1");
        verify(clinicRepository).save(any(Clinic.class));
        verify(professionalProfileRepository).findByUserId("user-1");
    }

    @Test
    void execute_userNotFound_throwsResourceNotFoundException() {
        CreateClinicDTO dto = new CreateClinicDTO();
        dto.setName("Clinic Silva");
        dto.setDescription("A great clinic");

        when(userRepository.findById("unknown-user")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown-user", dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User");

        verify(userRepository).findById("unknown-user");
    }

    @Test
    void execute_withoutProfessionalProfile_createsClinicWithoutMember() {
        CreateClinicDTO dto = new CreateClinicDTO();
        dto.setName("Clinic Silva");
        dto.setDescription("A great clinic");
        dto.setPhone("11999999999");
        dto.setAddress("Rua A, 123");
        dto.setCity("São Paulo");
        dto.setState("SP");
        dto.setZipCode("01310100");
        dto.setLatitude(-23.5505);
        dto.setLongitude(-46.6333);
        dto.setImageUrl("http://example.com/clinic.jpg");

        ClinicResponseDTO responseDTO = ClinicResponseDTO.builder()
                .id("clinic-1")
                .name(dto.getName())
                .ownerId("user-1")
                .build();

        when(userRepository.findById("user-1")).thenReturn(Optional.of(owner));
        when(clinicRepository.save(any(Clinic.class))).thenReturn(clinic);
        when(professionalProfileRepository.findByUserId("user-1")).thenReturn(Optional.empty());
        when(clinicRepository.saveAndFlush(any(Clinic.class))).thenReturn(clinic);
        when(clinicMapper.toResponseDTO(clinic)).thenReturn(responseDTO);

        ClinicResponseDTO result = service.execute("user-1", dto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("clinic-1");

        verify(userRepository).findById("user-1");
        verify(clinicRepository).save(any(Clinic.class));
        verify(professionalProfileRepository).findByUserId("user-1");
    }

    @Test
    void execute_allFieldsMapped_correctlyBuildsClinic() {
        CreateClinicDTO dto = new CreateClinicDTO();
        dto.setName("Clinic Complete");
        dto.setDescription("Complete description");
        dto.setPhone("1133334444");
        dto.setAddress("Av. Paulista, 1000");
        dto.setCity("São Paulo");
        dto.setState("SP");
        dto.setZipCode("01311100");
        dto.setLatitude(-23.5614);
        dto.setLongitude(-46.6560);
        dto.setImageUrl("http://example.com/complete-clinic.jpg");

        ClinicResponseDTO responseDTO = ClinicResponseDTO.builder()
                .id("clinic-1")
                .name(dto.getName())
                .description(dto.getDescription())
                .phone(dto.getPhone())
                .address(dto.getAddress())
                .city(dto.getCity())
                .state(dto.getState())
                .zipCode(dto.getZipCode())
                .latitude(dto.getLatitude())
                .longitude(dto.getLongitude())
                .imageUrl(dto.getImageUrl())
                .build();

        when(userRepository.findById("user-1")).thenReturn(Optional.of(owner));
        when(clinicRepository.save(any(Clinic.class))).thenReturn(clinic);
        when(professionalProfileRepository.findByUserId("user-1")).thenReturn(Optional.empty());
        when(clinicRepository.saveAndFlush(any(Clinic.class))).thenReturn(clinic);
        when(clinicMapper.toResponseDTO(clinic)).thenReturn(responseDTO);

        ClinicResponseDTO result = service.execute("user-1", dto);

        assertThat(result.getAddress()).isEqualTo("Av. Paulista, 1000");
        assertThat(result.getZipCode()).isEqualTo("01311100");
    }
}
