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
        service = new GetPatientProfileService(patientProfileRepository, userRepository, patientProfileMapper,
                org.mockito.Mockito.mock(PatientProfileDetails.class));
    }

    @Test
    void execute_returnsPatientProfileSuccessfully() {
        String userId = "user-123";

        User user = User.builder()
                .id(userId)
                .name("João Silva")
                .email("joao@example.com")
                .phone("11999999999")
                .cpf("12345678901")
                .birthDate(LocalDate.of(1990, 5, 15))
                .gender(Gender.MALE)
                .createdAt(LocalDateTime.now())
                .build();

        PatientProfile patientProfile = PatientProfile.builder()
                .id("pat-123")
                .user(user)
                .occupation("Engineer")
                .build();

        Map<String, Object> expectedResponse = Map.of(
                "id", "pat-123",
                "userId", userId,
                "name", "João Silva",
                "email", "joao@example.com",
                "occupation", "Engineer"
        );

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(patientProfileRepository.findByUserId(userId)).thenReturn(Optional.of(patientProfile));
        when(patientProfileMapper.toResponseMap(user, patientProfile)).thenReturn(expectedResponse);

        Map<String, Object> result = service.execute(userId);

        assertThat(result).isNotNull();
        assertThat(result.get("id")).isEqualTo("pat-123");
        assertThat(result.get("userId")).isEqualTo(userId);
        assertThat(result.get("name")).isEqualTo("João Silva");
        assertThat(result.get("occupation")).isEqualTo("Engineer");

        verify(userRepository).findById(userId);
        verify(patientProfileRepository).findByUserId(userId);
        verify(patientProfileMapper).toResponseMap(user, patientProfile);
    }

    @Test
    void execute_throwsResourceNotFoundException_whenUserNotFound() {
        String userId = "non-existent-user";

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(userId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User")
                .hasMessageContaining(userId);

        verify(userRepository).findById(userId);
    }

    @Test
    void execute_throwsResourceNotFoundException_whenPatientProfileNotFound() {
        String userId = "user-456";

        User user = User.builder()
                .id(userId)
                .name("Maria Santos")
                .email("maria@example.com")
                .phone("11988888888")
                .cpf("98765432109")
                .birthDate(LocalDate.of(1988, 3, 20))
                .gender(Gender.FEMALE)
                .createdAt(LocalDateTime.now())
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(patientProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(userId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Patient profile not found");

        verify(userRepository).findById(userId);
        verify(patientProfileRepository).findByUserId(userId);
    }

    @Test
    void execute_mapsAllFieldsCorrectly() {
        String userId = "user-789";

        LocalDateTime createdAt = LocalDateTime.now();
        User user = User.builder()
                .id(userId)
                .name("Test Patient")
                .email("test@example.com")
                .phone("11912345678")
                .cpf("12312312312")
                .birthDate(LocalDate.of(1995, 7, 10))
                .gender(Gender.OTHER)
                .imageUrl("https://example.com/avatar.jpg")
                .createdAt(createdAt)
                .build();

        PatientProfile patientProfile = PatientProfile.builder()
                .id("pat-789")
                .user(user)
                .occupation("Lawyer")
                .build();

        Map<String, Object> expectedMap = Map.of(
                "id", "pat-789",
                "userId", userId,
                "name", "Test Patient",
                "email", "test@example.com",
                "phone", "11912345678",
                "cpf", "12312312312",
                "occupation", "Lawyer",
                "birthDate", LocalDate.of(1995, 7, 10),
                "gender", Gender.OTHER,
                "imageUrl", "https://example.com/avatar.jpg"
        );

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(patientProfileRepository.findByUserId(userId)).thenReturn(Optional.of(patientProfile));
        when(patientProfileMapper.toResponseMap(user, patientProfile)).thenReturn(expectedMap);

        Map<String, Object> result = service.execute(userId);

        assertThat(result).isNotNull();
        assertThat(result.get("id")).isEqualTo("pat-789");
        assertThat(result.get("userId")).isEqualTo(userId);
        assertThat(result.get("name")).isEqualTo("Test Patient");
        assertThat(result.get("email")).isEqualTo("test@example.com");
        assertThat(result.get("occupation")).isEqualTo("Lawyer");
        assertThat(result.get("imageUrl")).isEqualTo("https://example.com/avatar.jpg");
    }
}
