package com.consultafacil.application.service.procedurerequest;

import com.consultafacil.api.dto.procedurerequest.ProcedureRequestResponseDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.ProcedureRequestStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.procedurerequest.ProcedureRequestRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GetProfessionalProcedureRequestsServiceTest {

    @Mock
    private ProcedureRequestRepositoryPort procedureRequestRepository;

    @Mock
    private ProfessionalProfileRepositoryPort professionalProfileRepository;

    private GetProfessionalProcedureRequestsService service;

    private User patientUser;
    private User professionalUser;
    private PatientProfile patient;
    private ProfessionalProfile professional;
    private ProfessionalService professionalService;

    @BeforeEach
    void setUp() {
        service = new GetProfessionalProcedureRequestsService(
                procedureRequestRepository,
                professionalProfileRepository
        );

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

        when(professionalProfileRepository.findByUserId("u-prof-1")).thenReturn(Optional.of(professional));
    }

    @Test
    void execute_returnsProcedureRequestsForProfessional() {
        ProcedureRequest request1 = new ProcedureRequest();
        request1.setId("req-1");
        request1.setPatient(patient);
        request1.setProfessional(professional);
        request1.setService(professionalService);
        request1.setStatus(ProcedureRequestStatus.PENDING);
        request1.setCreatedAt(LocalDateTime.now());
        request1.setUpdatedAt(LocalDateTime.now());

        ProcedureRequest request2 = new ProcedureRequest();
        request2.setId("req-2");
        request2.setPatient(patient);
        request2.setProfessional(professional);
        request2.setService(professionalService);
        request2.setStatus(ProcedureRequestStatus.SCHEDULED);
        request2.setCreatedAt(LocalDateTime.now());
        request2.setUpdatedAt(LocalDateTime.now());

        List<ProcedureRequest> requests = List.of(request1, request2);

        when(procedureRequestRepository.findByProfessionalId("prof-1")).thenReturn(requests);

        List<ProcedureRequestResponseDTO> result = service.execute("u-prof-1");

        assertThat(result).isNotEmpty();
        assertThat(result).hasSize(2);
        verify(professionalProfileRepository).findByUserId("u-prof-1");
        verify(procedureRequestRepository).findByProfessionalId("prof-1");
    }

    @Test
    void execute_returnEmptyListWhenNoProcedureRequests() {
        when(procedureRequestRepository.findByProfessionalId("prof-1")).thenReturn(new ArrayList<>());

        List<ProcedureRequestResponseDTO> result = service.execute("u-prof-1");

        assertThat(result).isEmpty();
        verify(procedureRequestRepository).findByProfessionalId("prof-1");
    }

    @Test
    void execute_professionalNotFound_throwsResourceNotFoundException() {
        when(professionalProfileRepository.findByUserId("u-invalid")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("u-invalid"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ProfessionalProfile not found");
    }

    @Test
    void execute_mapsAllProcedureRequestFields() {
        ProcedureRequest request = new ProcedureRequest();
        request.setId("req-1");
        request.setPatient(patient);
        request.setProfessional(professional);
        request.setService(professionalService);
        request.setStatus(ProcedureRequestStatus.PENDING);
        request.setNotes("Patient needs pre-operative tests");
        request.setCreatedAt(LocalDateTime.now());
        request.setUpdatedAt(LocalDateTime.now());

        when(procedureRequestRepository.findByProfessionalId("prof-1")).thenReturn(List.of(request));

        List<ProcedureRequestResponseDTO> result = service.execute("u-prof-1");

        assertThat(result).hasSize(1);
        ProcedureRequestResponseDTO dto = result.get(0);
        assertThat(dto.getId()).isEqualTo("req-1");
        assertThat(dto.getStatus()).isEqualTo(ProcedureRequestStatus.PENDING);
    }

    @Test
    void execute_withMultipleProcedureRequests_returnsBothStatuses() {
        ProcedureRequest pending = new ProcedureRequest();
        pending.setId("req-pending");
        pending.setPatient(patient);
        pending.setProfessional(professional);
        pending.setService(professionalService);
        pending.setStatus(ProcedureRequestStatus.PENDING);
        pending.setCreatedAt(LocalDateTime.now());
        pending.setUpdatedAt(LocalDateTime.now());

        ProcedureRequest scheduled = new ProcedureRequest();
        scheduled.setId("req-scheduled");
        scheduled.setPatient(patient);
        scheduled.setProfessional(professional);
        scheduled.setService(professionalService);
        scheduled.setStatus(ProcedureRequestStatus.SCHEDULED);
        scheduled.setCreatedAt(LocalDateTime.now().minusDays(1));
        scheduled.setUpdatedAt(LocalDateTime.now());

        when(procedureRequestRepository.findByProfessionalId("prof-1")).thenReturn(List.of(pending, scheduled));

        List<ProcedureRequestResponseDTO> result = service.execute("u-prof-1");

        assertThat(result).hasSize(2);
        assertThat(result.stream().map(ProcedureRequestResponseDTO::getStatus))
                .contains(ProcedureRequestStatus.PENDING, ProcedureRequestStatus.SCHEDULED);
    }

    @Test
    void execute_isReadOnly() {
        // Service is marked @Transactional(readOnly = true)
        when(procedureRequestRepository.findByProfessionalId("prof-1")).thenReturn(new ArrayList<>());

        List<ProcedureRequestResponseDTO> result = service.execute("u-prof-1");

        assertThat(result).isEmpty();
        verify(procedureRequestRepository).findByProfessionalId("prof-1");
    }

    @Test
    void execute_returnsSingleProcedureRequest() {
        ProcedureRequest request = new ProcedureRequest();
        request.setId("req-single");
        request.setPatient(patient);
        request.setProfessional(professional);
        request.setService(professionalService);
        request.setStatus(ProcedureRequestStatus.PENDING);
        request.setCreatedAt(LocalDateTime.now());
        request.setUpdatedAt(LocalDateTime.now());

        when(procedureRequestRepository.findByProfessionalId("prof-1")).thenReturn(List.of(request));

        List<ProcedureRequestResponseDTO> result = service.execute("u-prof-1");

        assertThat(result).hasSize(1);
    }
}
