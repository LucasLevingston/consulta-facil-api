package com.consultafacil.application.service.patient;

import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.Gender;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdatePatientProfileServiceTest {

    @Mock
    PatientProfileRepositoryPort patientProfileRepository;

    @Mock
    PatientProfileMapper patientProfileMapper;

    @Mock
    PatientProfileDetails details;

    @InjectMocks
    UpdatePatientProfileService service;

    private User user;
    private PatientProfile patientProfile;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        now = LocalDateTime.now();

        user = User.builder()
                .id("user-1")
                .name("João Silva")
                .email("joao@example.com")
                .phone("11999999999")
                .cpf("12345678901")
                .birthDate(LocalDate.of(1990, 5, 15))
                .gender(Gender.MALE)
                .role(UserRole.PATIENT)
                .createdAt(now)
                .updatedAt(now)
                .build();

        patientProfile = PatientProfile.builder()
                .id("pat-1")
                .user(user)
                .occupation("Engineer")
                .build();
    }

    @Test
    void execute_validUpdate_updatesOccupationSuccessfully() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("occupation", "Doctor");

        when(patientProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.of(patientProfile));
        when(patientProfileRepository.save(any(PatientProfile.class)))
                .thenReturn(patientProfile);

        Map<String, Object> expectedResponse = Map.of(
                "id", "pat-1",
                "userId", "user-1",
                "name", "João Silva",
                "occupation", "Doctor"
        );

        when(patientProfileMapper.toResponseMap(user, patientProfile))
                .thenReturn(expectedResponse);

        Map<String, Object> result = service.execute("user-1", updates);

        assertThat(result).isNotNull();
        assertThat(result.get("occupation")).isEqualTo("Doctor");

        ArgumentCaptor<PatientProfile> captor = ArgumentCaptor.forClass(PatientProfile.class);
        verify(patientProfileRepository).save(captor.capture());

        PatientProfile savedProfile = captor.getValue();
        assertThat(savedProfile.getOccupation()).isEqualTo("Doctor");
        verify(patientProfileRepository).findByUserId("user-1");
        verify(patientProfileMapper).toResponseMap(user, patientProfile);
    }

    @Test
    void execute_userNotFound_throwsResourceNotFoundException() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("occupation", "Doctor");

        when(patientProfileRepository.findByUserId("unknown"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown", updates))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Patient profile not found");

        verify(patientProfileRepository, never()).save(any(PatientProfile.class));
    }

    @Test
    void execute_emptyUpdates_savesSilently() {
        Map<String, Object> updates = new HashMap<>();

        when(patientProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.of(patientProfile));
        when(patientProfileRepository.save(any(PatientProfile.class)))
                .thenReturn(patientProfile);

        Map<String, Object> expectedResponse = Map.of(
                "id", "pat-1",
                "occupation", "Engineer"
        );

        when(patientProfileMapper.toResponseMap(user, patientProfile))
                .thenReturn(expectedResponse);

        Map<String, Object> result = service.execute("user-1", updates);

        assertThat(result).isNotNull();

        verify(patientProfileRepository).findByUserId("user-1");
        verify(patientProfileRepository).save(any(PatientProfile.class));
        verify(patientProfileMapper).toResponseMap(user, patientProfile);
    }

    @Test
    void execute_unknownFieldInUpdates_ignoresIt() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("occupation", "Lawyer");
        updates.put("unknownField", "should be ignored");

        when(patientProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.of(patientProfile));
        when(patientProfileRepository.save(any(PatientProfile.class)))
                .thenReturn(patientProfile);

        Map<String, Object> expectedResponse = Map.of(
                "id", "pat-1",
                "occupation", "Lawyer"
        );

        when(patientProfileMapper.toResponseMap(user, patientProfile))
                .thenReturn(expectedResponse);

        Map<String, Object> result = service.execute("user-1", updates);

        assertThat(result).isNotNull();

        ArgumentCaptor<PatientProfile> captor = ArgumentCaptor.forClass(PatientProfile.class);
        verify(patientProfileRepository).save(captor.capture());

        PatientProfile savedProfile = captor.getValue();
        assertThat(savedProfile.getOccupation()).isEqualTo("Lawyer");
    }

    @Test
    void execute_occupationToEmptyString_updates() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("occupation", "");

        when(patientProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.of(patientProfile));
        when(patientProfileRepository.save(any(PatientProfile.class)))
                .thenReturn(patientProfile);

        Map<String, Object> expectedResponse = Map.of(
                "id", "pat-1",
                "occupation", ""
        );

        when(patientProfileMapper.toResponseMap(user, patientProfile))
                .thenReturn(expectedResponse);

        service.execute("user-1", updates);

        ArgumentCaptor<PatientProfile> captor = ArgumentCaptor.forClass(PatientProfile.class);
        verify(patientProfileRepository).save(captor.capture());

        PatientProfile savedProfile = captor.getValue();
        assertThat(savedProfile.getOccupation()).isEmpty();
    }

    @Test
    void execute_occupationToNull_updates() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("occupation", null);

        when(patientProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.of(patientProfile));
        when(patientProfileRepository.save(any(PatientProfile.class)))
                .thenReturn(patientProfile);

        Map<String, Object> expectedResponse = Map.of(
                "id", "pat-1"
        );

        when(patientProfileMapper.toResponseMap(user, patientProfile))
                .thenReturn(expectedResponse);

        service.execute("user-1", updates);

        ArgumentCaptor<PatientProfile> captor = ArgumentCaptor.forClass(PatientProfile.class);
        verify(patientProfileRepository).save(captor.capture());

        PatientProfile savedProfile = captor.getValue();
        assertThat(savedProfile.getOccupation()).isNull();
    }

    @Test
    void execute_multipleOccupationUpdates_usesLatestValue() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("occupation", "First Job");

        when(patientProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.of(patientProfile));

        patientProfile.setOccupation("First Job");

        when(patientProfileRepository.save(any(PatientProfile.class)))
                .thenReturn(patientProfile);

        Map<String, Object> expectedResponse = Map.of(
                "id", "pat-1",
                "occupation", "First Job"
        );

        when(patientProfileMapper.toResponseMap(user, patientProfile))
                .thenReturn(expectedResponse);

        Map<String, Object> result = service.execute("user-1", updates);

        assertThat(result).isNotNull();
        assertThat(result.get("occupation")).isEqualTo("First Job");
    }

    @Test
    void execute_retrievesUserFromPatientProfile() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("occupation", "Nurse");

        when(patientProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.of(patientProfile));
        when(patientProfileRepository.save(any(PatientProfile.class)))
                .thenReturn(patientProfile);

        Map<String, Object> expectedResponse = Map.of(
                "id", "pat-1",
                "userId", "user-1",
                "name", "João Silva"
        );

        when(patientProfileMapper.toResponseMap(user, patientProfile))
                .thenReturn(expectedResponse);

        service.execute("user-1", updates);

        verify(patientProfileRepository).findByUserId("user-1");
        verify(patientProfileMapper).toResponseMap(user, patientProfile);
    }

    @Test
    void execute_mapsResponseCorrectly() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("occupation", "Architect");

        when(patientProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.of(patientProfile));
        when(patientProfileRepository.save(any(PatientProfile.class)))
                .thenReturn(patientProfile);

        Map<String, Object> expectedResponse = Map.of(
                "id", "pat-1",
                "userId", "user-1",
                "name", "João Silva",
                "email", "joao@example.com",
                "phone", "11999999999",
                "cpf", "12345678901",
                "birthDate", LocalDate.of(1990, 5, 15),
                "gender", Gender.MALE,
                "occupation", "Architect"
        );

        when(patientProfileMapper.toResponseMap(user, patientProfile))
                .thenReturn(expectedResponse);

        Map<String, Object> result = service.execute("user-1", updates);

        assertThat(result).containsAllEntriesOf(expectedResponse);
        verify(patientProfileMapper).toResponseMap(user, patientProfile);
    }

    @Test
    void execute_transactionality_savedProfileReturned() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("occupation", "Manager");

        PatientProfile updatedProfile = PatientProfile.builder()
                .id("pat-1")
                .user(user)
                .occupation("Manager")
                .build();

        when(patientProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.of(patientProfile));
        when(patientProfileRepository.save(any(PatientProfile.class)))
                .thenReturn(updatedProfile);

        Map<String, Object> expectedResponse = Map.of(
                "id", "pat-1",
                "occupation", "Manager"
        );

        when(patientProfileMapper.toResponseMap(user, updatedProfile))
                .thenReturn(expectedResponse);

        service.execute("user-1", updates);

        verify(patientProfileRepository).save(any(PatientProfile.class));
        verify(patientProfileMapper).toResponseMap(user, updatedProfile);
    }
}
