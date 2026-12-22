package com.consultafacil.application.service.procedurerequest;

import com.consultafacil.api.dto.procedurerequest.ProcedureRequestResponseDTO;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.ProcedureRequestStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CancelProcedureRequestServiceTest {

    @Mock ProcedureRequestRepositoryPort procedureRequestRepository;
    @Mock PatientProfileRepositoryPort patientProfileRepository;
    @Mock ProfessionalProfileRepositoryPort professionalProfileRepository;

    CancelProcedureRequestService service;

    User patientUser;
    User professionalUser;
    PatientProfile patient;
    ProfessionalProfile professional;
    ProcedureRequest procedureRequest;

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

        ProfessionalService service_entity = new ProfessionalService();
        service_entity.setId("srv-1");
        service_entity.setName("Procedimento Cardíaco");
        service_entity.setPrice(BigDecimal.valueOf(500));
        service_entity.setDurationMinutes(60);
        service_entity.setProfessional(professional);
        service_entity.setRequiresConsultation(true);

        procedureRequest = new ProcedureRequest();
        procedureRequest.setId("pr-1");
        procedureRequest.setPatient(patient);
        procedureRequest.setProfessional(professional);
        procedureRequest.setService(service_entity);
        procedureRequest.setStatus(ProcedureRequestStatus.PENDING);
        procedureRequest.setNotes("Initial request");

        service = new CancelProcedureRequestService(
                procedureRequestRepository,
                patientProfileRepository,
                professionalProfileRepository
        );

        when(procedureRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void execute_requestNotFound_throwsNotFoundException() {
        when(procedureRequestRepository.findById("invalid-id")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("invalid-id", "u-patient-1"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ProcedureRequest");
    }

    @Test
    void execute_patientCancelsRequest_successfullyCancels() {
        when(procedureRequestRepository.findById("pr-1")).thenReturn(Optional.of(procedureRequest));
        when(patientProfileRepository.findByUserId("u-patient-1")).thenReturn(Optional.of(patient));

        ProcedureRequestResponseDTO response = service.execute("pr-1", "u-patient-1");

        assertThat(response).isNotNull();
        assertThat(procedureRequest.getStatus()).isEqualTo(ProcedureRequestStatus.CANCELED);
    }

    @Test
    void execute_professionalCancelsRequest_successfullyCancels() {
        when(procedureRequestRepository.findById("pr-1")).thenReturn(Optional.of(procedureRequest));
        when(professionalProfileRepository.findByUserId("u-prof-1")).thenReturn(Optional.of(professional));

        ProcedureRequestResponseDTO response = service.execute("pr-1", "u-prof-1");

        assertThat(response).isNotNull();
        assertThat(procedureRequest.getStatus()).isEqualTo(ProcedureRequestStatus.CANCELED);
    }

    @Test
    void execute_unauthorizedUser_throwsBadRequest() {
        when(procedureRequestRepository.findById("pr-1")).thenReturn(Optional.of(procedureRequest));
        when(patientProfileRepository.findByUserId("u-other")).thenReturn(Optional.empty());
        when(professionalProfileRepository.findByUserId("u-other")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("pr-1", "u-other"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not authorized");
    }

    @Test
    void execute_userIsNotThePatient_throwsBadRequest() {
        PatientProfile otherPatient = new PatientProfile();
        otherPatient.setId("p-2");
        User otherUser = User.builder().id("u-other").email("other@email.com").name("Other Patient").password("x").role(UserRole.PATIENT).build();
        otherPatient.setUser(otherUser);

        when(procedureRequestRepository.findById("pr-1")).thenReturn(Optional.of(procedureRequest));
        when(patientProfileRepository.findByUserId("u-other")).thenReturn(Optional.of(otherPatient));

        assertThatThrownBy(() -> service.execute("pr-1", "u-other"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not authorized");
    }

    @Test
    void execute_requestAlreadyCompleted_throwsBadRequest() {
        procedureRequest.setStatus(ProcedureRequestStatus.COMPLETED);
        when(procedureRequestRepository.findById("pr-1")).thenReturn(Optional.of(procedureRequest));
        when(patientProfileRepository.findByUserId("u-patient-1")).thenReturn(Optional.of(patient));

        assertThatThrownBy(() -> service.execute("pr-1", "u-patient-1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cannot cancel a request with status");
    }

    @Test
    void execute_requestAlreadyCanceled_throwsBadRequest() {
        procedureRequest.setStatus(ProcedureRequestStatus.CANCELED);
        when(procedureRequestRepository.findById("pr-1")).thenReturn(Optional.of(procedureRequest));
        when(patientProfileRepository.findByUserId("u-patient-1")).thenReturn(Optional.of(patient));

        assertThatThrownBy(() -> service.execute("pr-1", "u-patient-1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cannot cancel a request with status");
    }

    @Test
    void execute_requestInScheduledStatus_successfullyCancels() {
        procedureRequest.setStatus(ProcedureRequestStatus.SCHEDULED);
        when(procedureRequestRepository.findById("pr-1")).thenReturn(Optional.of(procedureRequest));
        when(patientProfileRepository.findByUserId("u-patient-1")).thenReturn(Optional.of(patient));

        ProcedureRequestResponseDTO response = service.execute("pr-1", "u-patient-1");

        assertThat(response).isNotNull();
        assertThat(procedureRequest.getStatus()).isEqualTo(ProcedureRequestStatus.CANCELED);
    }
}
