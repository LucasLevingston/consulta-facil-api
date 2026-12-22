package com.consultafacil.application.service.procedurerequest;

import com.consultafacil.api.dto.procedurerequest.CreateProcedureRequestDTO;
import com.consultafacil.api.dto.procedurerequest.ProcedureRequestResponseDTO;
import com.consultafacil.application.observability.BusinessMetrics;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.ProcedureRequestStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.consultafacil.domain.port.out.procedurerequest.ProcedureRequestRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.consultafacil.domain.port.out.professional.service.ProfessionalServiceRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CreateProcedureRequestServiceTest {

    @Mock ProcedureRequestRepositoryPort procedureRequestRepository;
    @Mock ProfessionalServiceRepositoryPort professionalServiceRepository;
    @Mock ProfessionalProfileRepositoryPort professionalProfileRepository;
    @Mock PatientProfileRepositoryPort patientProfileRepository;
    @Mock BusinessMetrics businessMetrics;

    CreateProcedureRequestService service;

    User professionalUser;
    User patientUser;
    ProfessionalProfile professional;
    PatientProfile patient;
    ProfessionalService professionalService;

    @BeforeEach
    void setUp() {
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

        professionalService = new ProfessionalService();
        professionalService.setId("srv-1");
        professionalService.setName("Procedimento Cardíaco");
        professionalService.setPrice(BigDecimal.valueOf(500));
        professionalService.setDurationMinutes(60);
        professionalService.setProfessional(professional);
        professionalService.setRequiresConsultation(true);

        service = new CreateProcedureRequestService(
                procedureRequestRepository,
                professionalServiceRepository,
                professionalProfileRepository,
                patientProfileRepository,
                businessMetrics
        );

        when(professionalProfileRepository.findByUserId("u-prof-1")).thenReturn(Optional.of(professional));
        when(professionalServiceRepository.findById("srv-1")).thenReturn(Optional.of(professionalService));
        when(patientProfileRepository.findById("p-1")).thenReturn(Optional.of(patient));
        when(procedureRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void execute_validRequest_createsProcedureRequest() {
        CreateProcedureRequestDTO dto = new CreateProcedureRequestDTO();
        dto.setServiceId("srv-1");
        dto.setPatientId("p-1");
        dto.setNotes("Patient needs pre-operative tests");

        ProcedureRequestResponseDTO response = service.execute("u-prof-1", dto);

        assertThat(response).isNotNull();
        assertThat(response.getServiceId()).isEqualTo("srv-1");
        assertThat(response.getPatientId()).isEqualTo("p-1");
        assertThat(response.getNotes()).isEqualTo("Patient needs pre-operative tests");
        assertThat(response.getStatus()).isEqualTo(ProcedureRequestStatus.PENDING);
        verify(businessMetrics).recordProcedureRequestCreated();
    }

    @Test
    void execute_professionalNotFound_throwsNotFoundException() {
        when(professionalProfileRepository.findByUserId("u-invalid")).thenReturn(Optional.empty());

        CreateProcedureRequestDTO dto = new CreateProcedureRequestDTO();
        dto.setServiceId("srv-1");
        dto.setPatientId("p-1");

        assertThatThrownBy(() -> service.execute("u-invalid", dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ProfessionalProfile not found");
    }

    @Test
    void execute_serviceNotFound_throwsNotFoundException() {
        when(professionalServiceRepository.findById("invalid-srv")).thenReturn(Optional.empty());

        CreateProcedureRequestDTO dto = new CreateProcedureRequestDTO();
        dto.setServiceId("invalid-srv");
        dto.setPatientId("p-1");

        assertThatThrownBy(() -> service.execute("u-prof-1", dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ProfessionalService");
    }

    @Test
    void execute_serviceDoesNotBelongToProfessional_throwsBadRequest() {
        ProfessionalProfile otherProfessional = new ProfessionalProfile();
        otherProfessional.setId("prof-2");
        User otherUser = User.builder().id("u-other").email("other@email.com").name("Dr. Other").password("x").role(UserRole.PROFESSIONAL).build();
        otherUser.setId("u-other");
        otherProfessional.setUser(otherUser);

        professionalService.setProfessional(otherProfessional);

        CreateProcedureRequestDTO dto = new CreateProcedureRequestDTO();
        dto.setServiceId("srv-1");
        dto.setPatientId("p-1");

        assertThatThrownBy(() -> service.execute("u-prof-1", dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Service does not belong to this professional");
    }

    @Test
    void execute_serviceDoesNotRequireConsultation_throwsBadRequest() {
        professionalService.setRequiresConsultation(false);

        CreateProcedureRequestDTO dto = new CreateProcedureRequestDTO();
        dto.setServiceId("srv-1");
        dto.setPatientId("p-1");

        assertThatThrownBy(() -> service.execute("u-prof-1", dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not require a prior consultation");
    }

    @Test
    void execute_patientNotFound_throwsNotFoundException() {
        when(patientProfileRepository.findById("invalid-p")).thenReturn(Optional.empty());

        CreateProcedureRequestDTO dto = new CreateProcedureRequestDTO();
        dto.setServiceId("srv-1");
        dto.setPatientId("invalid-p");

        assertThatThrownBy(() -> service.execute("u-prof-1", dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("PatientProfile");
    }

    @Test
    void execute_withNullNotes_createsRequestSuccessfully() {
        CreateProcedureRequestDTO dto = new CreateProcedureRequestDTO();
        dto.setServiceId("srv-1");
        dto.setPatientId("p-1");
        dto.setNotes(null);

        ProcedureRequestResponseDTO response = service.execute("u-prof-1", dto);

        assertThat(response).isNotNull();
        assertThat(response.getNotes()).isNull();
    }
}
