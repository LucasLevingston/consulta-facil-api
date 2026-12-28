package com.consultafacil.application.service.patient;

import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.Gender;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GetAllPatientsServiceTest {

    @Mock
    PatientProfileRepositoryPort patientProfileRepository;

    @Mock
    PatientProfileMapper patientProfileMapper;

    @Mock
    AppointmentRepositoryPort appointmentRepository;

    GetAllPatientsService service;

    @BeforeEach
    void setUp() {
        service = new GetAllPatientsService(patientProfileRepository, patientProfileMapper, appointmentRepository);
    }

    @Test
    void execute_returnsPaginatedPatients() {
        Pageable pageable = PageRequest.of(0, 10);

        User user1 = User.builder()
                .id("user-1")
                .name("João Silva")
                .email("joao@example.com")
                .phone("11999999999")
                .cpf("12345678901")
                .birthDate(LocalDate.of(1990, 5, 15))
                .gender(Gender.MALE)
                .createdAt(LocalDateTime.now())
                .build();

        PatientProfile patient1 = PatientProfile.builder()
                .id("pat-1")
                .user(user1)
                .occupation("Engineer")
                .build();

        User user2 = User.builder()
                .id("user-2")
                .name("Maria Santos")
                .email("maria@example.com")
                .phone("11988888888")
                .cpf("98765432109")
                .birthDate(LocalDate.of(1988, 3, 20))
                .gender(Gender.FEMALE)
                .createdAt(LocalDateTime.now())
                .build();

        PatientProfile patient2 = PatientProfile.builder()
                .id("pat-2")
                .user(user2)
                .occupation("Doctor")
                .build();

        Page<PatientProfile> page = new PageImpl<>(List.of(patient1, patient2), pageable, 2);

        when(patientProfileRepository.findAll(pageable)).thenReturn(page);

        Map<String, Object> map1 = Map.of(
                "id", "pat-1",
                "userId", "user-1",
                "name", "João Silva",
                "occupation", "Engineer"
        );

        Map<String, Object> map2 = Map.of(
                "id", "pat-2",
                "userId", "user-2",
                "name", "Maria Santos",
                "occupation", "Doctor"
        );

        when(patientProfileMapper.toResponseMap(user1, patient1)).thenReturn(map1);
        when(patientProfileMapper.toResponseMap(user2, patient2)).thenReturn(map2);

        Page<Map<String, Object>> result = service.execute("", pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(2);

        verify(patientProfileRepository).findAll(pageable);
    }

    @Test
    void execute_emptyPage_whenNoPatientsFound() {
        Pageable pageable = PageRequest.of(0, 10);

        Page<PatientProfile> emptyPage = new PageImpl<>(Collections.emptyList(), pageable, 0);

        when(patientProfileRepository.findAll(pageable)).thenReturn(emptyPage);

        Page<Map<String, Object>> result = service.execute("", pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
    }

    @Test
    void execute_mapsAllFieldsCorrectly() {
        Pageable pageable = PageRequest.of(0, 10);

        LocalDateTime createdAt = LocalDateTime.now();
        User user = User.builder()
                .id("user-100")
                .name("Test Patient")
                .email("test@example.com")
                .phone("11912345678")
                .cpf("12312312312")
                .birthDate(LocalDate.of(1995, 7, 10))
                .gender(Gender.OTHER)
                .imageUrl("https://example.com/avatar.jpg")
                .createdAt(createdAt)
                .build();

        PatientProfile patient = PatientProfile.builder()
                .id("pat-100")
                .user(user)
                .occupation("Lawyer")
                .build();

        Page<PatientProfile> page = new PageImpl<>(List.of(patient), pageable, 1);

        when(patientProfileRepository.findAll(pageable)).thenReturn(page);

        Map<String, Object> expectedMap = Map.of(
                "id", "pat-100",
                "userId", "user-100",
                "name", "Test Patient",
                "email", "test@example.com",
                "phone", "11912345678",
                "cpf", "12312312312",
                "occupation", "Lawyer",
                "birthDate", LocalDate.of(1995, 7, 10),
                "gender", Gender.OTHER,
                "imageUrl", "https://example.com/avatar.jpg"
        );

        when(patientProfileMapper.toResponseMap(user, patient)).thenReturn(expectedMap);

        Page<Map<String, Object>> result = service.execute("", pageable);

        assertThat(result.getContent()).hasSize(1);
        Map<String, Object> responseMap = result.getContent().get(0);
        assertThat(responseMap.get("id")).isEqualTo("pat-100");
        assertThat(responseMap.get("userId")).isEqualTo("user-100");
        assertThat(responseMap.get("name")).isEqualTo("Test Patient");
        assertThat(responseMap.get("occupation")).isEqualTo("Lawyer");
    }

    @Test
    void execute_respectsPagination() {
        Pageable pageZero = PageRequest.of(0, 10);
        Pageable pageOne = PageRequest.of(1, 10);

        User user1 = User.builder().id("user-1").name("Patient 1").build();
        PatientProfile p1 = PatientProfile.builder().id("pat-1").user(user1).build();

        User user2 = User.builder().id("user-2").name("Patient 2").build();
        PatientProfile p2 = PatientProfile.builder().id("pat-2").user(user2).build();

        Page<PatientProfile> page0 = new PageImpl<>(List.of(p1), pageZero, 2);
        Page<PatientProfile> page1 = new PageImpl<>(List.of(p2), pageOne, 2);

        when(patientProfileRepository.findAll(pageZero)).thenReturn(page0);
        when(patientProfileRepository.findAll(pageOne)).thenReturn(page1);

        when(patientProfileMapper.toResponseMap(user1, p1))
                .thenReturn(Map.of("id", "pat-1", "name", "Patient 1"));
        when(patientProfileMapper.toResponseMap(user2, p2))
                .thenReturn(Map.of("id", "pat-2", "name", "Patient 2"));

        Page<Map<String, Object>> resultPage0 = service.execute("", pageZero);
        Page<Map<String, Object>> resultPage1 = service.execute("", pageOne);

        assertThat(resultPage0.getNumber()).isZero();
        assertThat(resultPage0.getContent()).hasSize(1);
        assertThat(resultPage1.getNumber()).isEqualTo(1);
        assertThat(resultPage1.getContent()).hasSize(1);
    }
}
