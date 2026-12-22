package com.consultafacil.application.service.patient;

import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.Gender;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetPatientProfileServiceTest {

    @Mock
    PatientProfileRepositoryPort patientProfileRepository;

    @Mock
    UserRepositoryPort userRepository;

    @Mock
    PatientProfileMapper patientProfileMapper;

    GetPatientProfileService service;

    @BeforeEach
    void setUp() {
        service = new GetPatientProfileService(patientProfileRepository, userRepository, patientProfileMapper);
    }

    @Test
    void execute_returnsPatientProfile_whenBothUserAndProfileExist() {
        LocalDateTime now = LocalDateTime.now();

        User user = User.builder()
                .id("user-1")
                .name("João Silva")
                .email("joao@example.com")
                .phone("11999999999")
                .cpf("12345678901")
                .birthDate(LocalDate.of(1990, 5, 15))
                .gender(Gender.MALE)
                .imageUrl("https://example.com/avatar.jpg")
                .createdAt(now)
                .updatedAt(now)
                .build();

        PatientProfile patientProfile = PatientProfile.builder()
                .id("pat-1")
                .user(user)
                .occupation("Engineer")
                .build();

        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(patientProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(patientProfile));

        Map<String, Object> expectedMap = Map.of(
                "id", "pat-1",
                "userId", "user-1",
                "name", "João Silva",
                "email", "joao@example.com",
                "phone", "11999999999",
                "cpf", "12345678901",
                "occupation", "Engineer"
        );

        when(patientProfileMapper.toResponseMap(user, patientProfile)).thenReturn(expectedMap);

        Map<String, Object> result = service.execute("user-1");

        assertThat(result).isNotNull();
        assertThat(result.get("id")).isEqualTo("pat-1");
        assertThat(result.get("name")).isEqualTo("João Silva");

        verify(userRepository).findById("user-1");
        verify(patientProfileRepository).findByUserId("user-1");
        verify(patientProfileMapper).toResponseMap(user, patientProfile);
    }

    @Test
    void execute_userNotFound_throwsResourceNotFoundException() {
        when(userRepository.findById("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User");
    }

    @Test
    void execute_patientProfileNotFound_throwsResourceNotFoundException() {
        User user = User.builder().id("user-1").build();

        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(patientProfileRepository.findByUserId("user-1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("user-1"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Patient profile not found");
    }

    @Test
    void execute_mapsAllFieldsCorrectly() {
        LocalDateTime createdAt = LocalDateTime.now();
        LocalDateTime updatedAt = LocalDateTime.now();

        User user = User.builder()
                .id("user-100")
                .name("Test Patient")
                .email("test@example.com")
                .phone("11912345678")
                .cpf("12312312312")
                .birthDate(LocalDate.of(1995, 7, 10))
                .gender(Gender.FEMALE)
                .imageUrl("https://example.com/avatar.jpg")
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .build();

        PatientProfile patientProfile = PatientProfile.builder()
                .id("pat-100")
                .user(user)
                .occupation("Doctor")
                .build();

        when(userRepository.findById("user-100")).thenReturn(Optional.of(user));
        when(patientProfileRepository.findByUserId("user-100")).thenReturn(Optional.of(patientProfile));

        Map<String, Object> expectedMap = Map.of(
                "id", "pat-100",
                "userId", "user-100",
                "name", "Test Patient",
                "email", "test@example.com",
                "phone", "11912345678",
                "cpf", "12312312312",
                "occupation", "Doctor",
                "birthDate", LocalDate.of(1995, 7, 10),
                "gender", Gender.FEMALE,
                "imageUrl", "https://example.com/avatar.jpg",
                "createdAt", createdAt,
                "updatedAt", updatedAt
        );

        when(patientProfileMapper.toResponseMap(user, patientProfile)).thenReturn(expectedMap);

        Map<String, Object> result = service.execute("user-100");

        assertThat(result.get("id")).isEqualTo("pat-100");
        assertThat(result.get("userId")).isEqualTo("user-100");
        assertThat(result.get("name")).isEqualTo("Test Patient");
        assertThat(result.get("email")).isEqualTo("test@example.com");
        assertThat(result.get("phone")).isEqualTo("11912345678");
        assertThat(result.get("occupation")).isEqualTo("Doctor");
    }

    @Test
    void execute_calledWithValidUserId_retrievesBothRepositories() {
        User user = User.builder().id("user-1").build();
        PatientProfile profile = PatientProfile.builder().id("pat-1").user(user).build();

        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(patientProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(profile));
        when(patientProfileMapper.toResponseMap(user, profile))
                .thenReturn(Map.of("id", "pat-1"));

        service.execute("user-1");

        verify(userRepository).findById("user-1");
        verify(patientProfileRepository).findByUserId("user-1");
    }
}
