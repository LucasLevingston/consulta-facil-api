package com.consultafacil.application.service.procedurerequest;

import com.consultafacil.api.dto.procedurerequest.ProcedureRequestResponseDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.ProcedureRequestStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.consultafacil.domain.port.out.procedurerequest.ProcedureRequestRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GetPatientProcedureRequestsServiceTest {

    @Mock ProcedureRequestRepositoryPort procedureRequestRepository;
    @Mock PatientProfileRepositoryPort patientProfileRepository;

    GetPatientProcedureRequestsService service;

    User patientUser;
    PatientProfile patient;
    User professionalUser;
    ProfessionalProfile professional;
    ProfessionalService professionalService;

    @BeforeEach
    void setUp() {
        patientUser = User.builder()
                .id("u-patient-1")
                .email("patient@email.com")
                .name("João Patient")
                .password("x")
                .role(UserRole.PATIENT)
                .build();

        patient = new PatientProfile();
        patient.setId("p-1");
        patient.setUser(patientUser);

        professionalUser = User.builder()
                .id("u-prof-1")
                .email("doctor@email.com")
                .name("Dr. Silva")
                .password("x")
                .role(UserRole.PROFESSIONAL)
                .build();

        professional = new ProfessionalProfile();
        professional.setId("prof-1");
        professional.setUser(professionalUser);
        professional.setSpecialty(Specialty.CARDIOLOGIA);

        professionalService = new ProfessionalService();
        professionalService.setId("srv-1");
        professionalService.setName("Procedimento Cardíaco");
        professionalService.setPrice(BigDecimal.valueOf(500));
        professionalService.setDurationMinutes(60);
        professionalService.setProfessional(professional);
        professionalService.setRequiresConsultation(true);

        service = new GetPatientProcedureRequestsService(
                procedureRequestRepository,
                patientProfileRepository
        );
    }

    @Test
    void execute_patientUserNotFound_throwsNotFoundException() {
        when(patientProfileRepository.findByUserId("u-invalid")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("u-invalid"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("PatientProfile not found");
    }

    @Test
    void execute_noRequests_returnsEmptyList() {
        when(patientProfileRepository.findByUserId("u-patient-1")).thenReturn(Optional.of(patient));
        when(procedureRequestRepository.findByPatientId("p-1")).thenReturn(Collections.emptyList());

        List<ProcedureRequestResponseDTO> response = service.execute("u-patient-1");

        assertThat(response).isNotNull().isEmpty();
    }

    @Test
    void execute_multipleRequests_returnsAllRequests() {
        ProcedureRequest request1 = new ProcedureRequest();
        request1.setId("pr-1");
        request1.setPatient(patient);
        request1.setProfessional(professional);
        request1.setService(professionalService);
        request1.setStatus(ProcedureRequestStatus.PENDING);
        request1.setNotes("First request");
        request1.setCreatedAt(LocalDateTime.now().minusDays(2));
        request1.setUpdatedAt(LocalDateTime.now().minusDays(2));

        ProcedureRequest request2 = new ProcedureRequest();
        request2.setId("pr-2");
        request2.setPatient(patient);
        request2.setProfessional(professional);
        request2.setService(professionalService);
        request2.setStatus(ProcedureRequestStatus.SCHEDULED);
        request2.setNotes("Second request");
        request2.setCreatedAt(LocalDateTime.now().minusDays(1));
        request2.setUpdatedAt(LocalDateTime.now().minusDays(1));

        when(patientProfileRepository.findByUserId("u-patient-1")).thenReturn(Optional.of(patient));
        when(procedureRequestRepository.findByPatientId("p-1")).thenReturn(Arrays.asList(request1, request2));

        List<ProcedureRequestResponseDTO> response = service.execute("u-patient-1");

        assertThat(response).hasSize(2);
        assertThat(response.get(0).getId()).isEqualTo("pr-1");
        assertThat(response.get(0).getStatus()).isEqualTo(ProcedureRequestStatus.PENDING);
        assertThat(response.get(1).getId()).isEqualTo("pr-2");
        assertThat(response.get(1).getStatus()).isEqualTo(ProcedureRequestStatus.SCHEDULED);
    }

    @Test
    void execute_singleRequest_returnsRequestWithAllDetails() {
        ProcedureRequest request = new ProcedureRequest();
        request.setId("pr-1");
        request.setPatient(patient);
        request.setProfessional(professional);
        request.setService(professionalService);
        request.setStatus(ProcedureRequestStatus.PENDING);
        request.setNotes("Test procedure");
        request.setCreatedAt(LocalDateTime.now());
        request.setUpdatedAt(LocalDateTime.now());

        when(patientProfileRepository.findByUserId("u-patient-1")).thenReturn(Optional.of(patient));
        when(procedureRequestRepository.findByPatientId("p-1")).thenReturn(List.of(request));

        List<ProcedureRequestResponseDTO> response = service.execute("u-patient-1");

        assertThat(response).hasSize(1);
        ProcedureRequestResponseDTO dto = response.get(0);
        assertThat(dto.getId()).isEqualTo("pr-1");
        assertThat(dto.getPatientId()).isEqualTo("p-1");
        assertThat(dto.getPatientName()).isEqualTo("João Patient");
        assertThat(dto.getProfessionalId()).isEqualTo("prof-1");
        assertThat(dto.getProfessionalName()).isEqualTo("Dr. Silva");
        assertThat(dto.getServiceName()).isEqualTo("Procedimento Cardíaco");
        assertThat(dto.getServicePrice()).isEqualTo(BigDecimal.valueOf(500));
        assertThat(dto.getServiceDurationMinutes()).isEqualTo(60);
        assertThat(dto.getNotes()).isEqualTo("Test procedure");
        assertThat(dto.getStatus()).isEqualTo(ProcedureRequestStatus.PENDING);
    }

    @Test
    void execute_requestWithCompletedStatus_returnsRequest() {
        ProcedureRequest request = new ProcedureRequest();
        request.setId("pr-1");
        request.setPatient(patient);
        request.setProfessional(professional);
        request.setService(professionalService);
        request.setStatus(ProcedureRequestStatus.COMPLETED);
        request.setNotes("Completed procedure");

        when(patientProfileRepository.findByUserId("u-patient-1")).thenReturn(Optional.of(patient));
        when(procedureRequestRepository.findByPatientId("p-1")).thenReturn(List.of(request));

        List<ProcedureRequestResponseDTO> response = service.execute("u-patient-1");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getStatus()).isEqualTo(ProcedureRequestStatus.COMPLETED);
    }
}
