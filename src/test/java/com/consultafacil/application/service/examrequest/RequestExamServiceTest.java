package com.consultafacil.application.service.examrequest;

import com.consultafacil.api.dto.exam.CreateExamRequestDTO;
import com.consultafacil.api.dto.exam.ExamRequestResponseDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.core.security.OwnershipValidator;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.ExamRequestStatus;
import com.consultafacil.domain.enums.ExamType;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.access.AccessDeniedException;
import org.mockito.Mock;
import com.consultafacil.domain.port.out.StoragePort;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RequestExamServiceTest {

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock ProfessionalProfileRepositoryPort professionalProfileRepository;
    @Mock ExamRequestRepositoryPort examRequestRepository;
    @Mock StoragePort storagePort;
    @Spy OwnershipValidator ownershipValidator = new OwnershipValidator();

    RequestExamService service;

    User patientUser;
    User professionalUser;
    PatientProfile patient;
    ProfessionalProfile professional;
    Appointment appointment;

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

        appointment = new Appointment();
        appointment.setId("appt-1");
        appointment.setPatient(patient);
        appointment.setProfessional(professional);
        appointment.setScheduledAt(LocalDateTime.now().plusDays(2));

        service = new RequestExamService(
                appointmentRepository,
                professionalProfileRepository,
                examRequestRepository,
                ownershipValidator,
                storagePort
        );

        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        when(professionalProfileRepository.findByUserId("u-prof-1")).thenReturn(Optional.of(professional));
        when(examRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void execute_validRequest_createsExamRequest() {
        CreateExamRequestDTO dto = new CreateExamRequestDTO();
        dto.setExamName(ExamType.HEMOGRAMA_COMPLETO);
        dto.setInstructions("Fasting required");

        ExamRequestResponseDTO response = service.execute("appt-1", "u-prof-1", dto);

        assertThat(response).isNotNull();
        assertThat(response.getExamName()).isEqualTo(ExamType.HEMOGRAMA_COMPLETO);
        assertThat(response.getInstructions()).isEqualTo("Fasting required");
        assertThat(response.getStatus()).isEqualTo(ExamRequestStatus.PENDING);
    }

    @Test
    void execute_appointmentNotFound_throwsNotFoundException() {
        when(appointmentRepository.findById("invalid-appt")).thenReturn(Optional.empty());

        CreateExamRequestDTO dto = new CreateExamRequestDTO();
        dto.setExamName(ExamType.HEMOGRAMA_COMPLETO);
        dto.setInstructions("Fasting required");

        assertThatThrownBy(() -> service.execute("invalid-appt", "u-prof-1", dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Appointment");
    }

    @Test
    void execute_professionalNotFound_throwsNotFoundException() {
        when(professionalProfileRepository.findByUserId("u-prof-1")).thenReturn(Optional.empty());

        CreateExamRequestDTO dto = new CreateExamRequestDTO();
        dto.setExamName(ExamType.HEMOGRAMA_COMPLETO);
        dto.setInstructions("Fasting required");

        assertThatThrownBy(() -> service.execute("appt-1", "u-prof-1", dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Professional profile not found");
    }

    @Test
    void execute_withoutInstructions_createsExamRequest() {
        CreateExamRequestDTO dto = new CreateExamRequestDTO();
        dto.setExamName(ExamType.GLICEMIA_JEJUM);
        dto.setInstructions(null);

        ExamRequestResponseDTO response = service.execute("appt-1", "u-prof-1", dto);

        assertThat(response).isNotNull();
        assertThat(response.getExamName()).isEqualTo(ExamType.GLICEMIA_JEJUM);
        assertThat(response.getInstructions()).isNull();
    }

    @Test
    void execute_returnsResponseWithPatientDetails() {
        CreateExamRequestDTO dto = new CreateExamRequestDTO();
        dto.setExamName(ExamType.TSH);
        dto.setInstructions("Morning collection");

        ExamRequestResponseDTO response = service.execute("appt-1", "u-prof-1", dto);

        assertThat(response.getPatientId()).isEqualTo("p-1");
        assertThat(response.getPatientName()).isEqualTo("João Patient");
        assertThat(response.getProfessionalId()).isEqualTo("prof-1");
        assertThat(response.getProfessionalName()).isEqualTo("Dr. Silva");
        assertThat(response.getAppointmentId()).isEqualTo("appt-1");
    }

    @Test
    void execute_multipleExamTypes_createsRequestForEachType() {
        CreateExamRequestDTO dto1 = new CreateExamRequestDTO();
        dto1.setExamName(ExamType.COLESTEROL_TOTAL);
        dto1.setInstructions("Fasting");

        CreateExamRequestDTO dto2 = new CreateExamRequestDTO();
        dto2.setExamName(ExamType.TRIGLICERIDEOS);
        dto2.setInstructions("Fasting");

        ExamRequestResponseDTO response1 = service.execute("appt-1", "u-prof-1", dto1);
        ExamRequestResponseDTO response2 = service.execute("appt-1", "u-prof-1", dto2);

        assertThat(response1.getExamName()).isEqualTo(ExamType.COLESTEROL_TOTAL);
        assertThat(response2.getExamName()).isEqualTo(ExamType.TRIGLICERIDEOS);
    }

    @Test
    void execute_returnResponseHasNullFileDetailsInitially() {
        CreateExamRequestDTO dto = new CreateExamRequestDTO();
        dto.setExamName(ExamType.ELETROCARDIOGRAMA);
        dto.setInstructions("No prep needed");

        ExamRequestResponseDTO response = service.execute("appt-1", "u-prof-1", dto);

        assertThat(response.getFileUrl()).isNull();
        assertThat(response.getFileName()).isNull();
        assertThat(response.getProfessionalNotes()).isNull();
    }

    @Test
    void execute_otherProfessional_deniedAndNothingSaved() {
        CreateExamRequestDTO dto = new CreateExamRequestDTO();
        dto.setExamName(ExamType.TSH);
        dto.setInstructions("No prep");

        assertThatThrownBy(() -> service.execute("appt-1", "u-other-prof", dto))
                .isInstanceOf(AccessDeniedException.class);

        verify(examRequestRepository, never()).save(any());
        verify(professionalProfileRepository, never()).findByUserId(anyString());
    }

    @Test
    void execute_patientOfAppointment_deniedAndNothingSaved() {
        CreateExamRequestDTO dto = new CreateExamRequestDTO();
        dto.setExamName(ExamType.TSH);
        dto.setInstructions("No prep");

        assertThatThrownBy(() -> service.execute("appt-1", "u-patient-1", dto))
                .isInstanceOf(AccessDeniedException.class);

        verify(examRequestRepository, never()).save(any());
    }

    @Test
    void execute_adminWhoIsNotAppointmentProfessional_deniedAndNothingSaved() {
        CreateExamRequestDTO dto = new CreateExamRequestDTO();
        dto.setExamName(ExamType.TSH);
        dto.setInstructions("No prep");

        assertThatThrownBy(() -> service.execute("appt-1", "u-admin", dto))
                .isInstanceOf(AccessDeniedException.class);

        verify(examRequestRepository, never()).save(any());
    }
}
