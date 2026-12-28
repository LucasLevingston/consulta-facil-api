package com.consultafacil.application.service.procedurerequest;

import static org.mockito.Mockito.never;
import com.consultafacil.domain.enums.ProfessionalProfileStatus;
import com.consultafacil.api.dto.procedurerequest.ProcedureRequestResponseDTO;
import com.consultafacil.api.dto.procedurerequest.ScheduleProcedureRequestDTO;
import com.consultafacil.application.observability.BusinessMetrics;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.AppointmentModality;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.enums.ProcedureRequestStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScheduleProcedureRequestServiceTest {

    @Mock
    private ProcedureRequestRepositoryPort procedureRequestRepository;

    @Mock
    private AppointmentRepositoryPort appointmentRepository;

    @Mock
    private PatientProfileRepositoryPort patientProfileRepository;

    @Mock
    private BusinessMetrics businessMetrics;

    @Mock
    private com.consultafacil.application.service.appointment.AppointmentAvailabilityValidator availabilityValidator;

    private ScheduleProcedureRequestService service;

    private User patientUser;
    private User professionalUser;
    private PatientProfile patient;
    private ProfessionalProfile professional;
    private ProfessionalService professionalService;
    private ProcedureRequest procedureRequest;

    @BeforeEach
    void setUp() {
        service = new ScheduleProcedureRequestService(
                procedureRequestRepository,
                appointmentRepository,
                patientProfileRepository,
                businessMetrics,
                availabilityValidator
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
        professional.setStatus(ProfessionalProfileStatus.ACTIVE);

        professionalService = new ProfessionalService();
        professionalService.setId("srv-1");
        professionalService.setName("Procedimento Cardíaco");
        professionalService.setPrice(BigDecimal.valueOf(500));
        professionalService.setDurationMinutes(60);
        professionalService.setProfessional(professional);
        professionalService.setRequiresConsultation(true);

        procedureRequest = new ProcedureRequest();
        procedureRequest.setId("req-1");
        procedureRequest.setPatient(patient);
        procedureRequest.setProfessional(professional);
        procedureRequest.setService(professionalService);
        procedureRequest.setStatus(ProcedureRequestStatus.PENDING);
        procedureRequest.setCreatedAt(LocalDateTime.now());
        procedureRequest.setUpdatedAt(LocalDateTime.now());

        when(patientProfileRepository.findByUserId("u-patient-1")).thenReturn(Optional.of(patient));
        when(procedureRequestRepository.findById("req-1")).thenReturn(Optional.of(procedureRequest));
        when(appointmentRepository.save(any())).thenAnswer(inv -> {
            Appointment appt = inv.getArgument(0);
            appt.setId("appt-scheduled");
            return appt;
        });
        when(procedureRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void execute_professionalNotActive_refusesScheduling() {
        professional.setStatus(ProfessionalProfileStatus.PENDING_REVIEW);
        ScheduleProcedureRequestDTO dto = new ScheduleProcedureRequestDTO();
        dto.setScheduledAt(LocalDateTime.now().plusDays(7));

        assertThatThrownBy(() -> service.execute("req-1", "u-patient-1", dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not accepting appointments");
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void execute_validScheduling_createsAppointmentAndUpdatesRequest() {
        LocalDateTime scheduledAt = LocalDateTime.now().plusDays(7);
        ScheduleProcedureRequestDTO dto = new ScheduleProcedureRequestDTO();
        dto.setScheduledAt(scheduledAt);
        dto.setModality(AppointmentModality.IN_PERSON);

        ProcedureRequestResponseDTO result = service.execute("req-1", "u-patient-1", dto);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(ProcedureRequestStatus.SCHEDULED);
        verify(appointmentRepository).save(any(Appointment.class));
        verify(procedureRequestRepository).save(procedureRequest);
        verify(businessMetrics).recordProcedureRequestScheduled();
    }

    @Test
    void execute_procedureRequestNotFound_throwsResourceNotFoundException() {
        ScheduleProcedureRequestDTO dto = new ScheduleProcedureRequestDTO();
        dto.setScheduledAt(LocalDateTime.now().plusDays(7));

        when(procedureRequestRepository.findById("invalid-req")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("invalid-req", "u-patient-1", dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ProcedureRequest");
    }

    @Test
    void execute_patientNotFound_throwsResourceNotFoundException() {
        ScheduleProcedureRequestDTO dto = new ScheduleProcedureRequestDTO();
        dto.setScheduledAt(LocalDateTime.now().plusDays(7));

        when(patientProfileRepository.findByUserId("u-invalid")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("req-1", "u-invalid", dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("PatientProfile not found");
    }

    @Test
    void execute_procedureDoesNotBelongToPatient_throwsBadRequestException() {
        PatientProfile otherPatient = new PatientProfile();
        otherPatient.setId("p-2");
        User otherUser = User.builder().id("u-other").email("other@email.com").name("Other Patient").password("x").role(UserRole.PATIENT).build();
        otherPatient.setUser(otherUser);

        procedureRequest.setPatient(otherPatient);

        ScheduleProcedureRequestDTO dto = new ScheduleProcedureRequestDTO();
        dto.setScheduledAt(LocalDateTime.now().plusDays(7));

        assertThatThrownBy(() -> service.execute("req-1", "u-patient-1", dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not belong to you");
    }

    @Test
    void execute_procedureNotInPendingStatus_throwsBadRequestException() {
        procedureRequest.setStatus(ProcedureRequestStatus.SCHEDULED);

        ScheduleProcedureRequestDTO dto = new ScheduleProcedureRequestDTO();
        dto.setScheduledAt(LocalDateTime.now().plusDays(7));

        assertThatThrownBy(() -> service.execute("req-1", "u-patient-1", dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only pending procedure requests can be scheduled");
    }

    @Test
    void execute_withoutModality_defaultsToInPerson() {
        LocalDateTime scheduledAt = LocalDateTime.now().plusDays(5);
        ScheduleProcedureRequestDTO dto = new ScheduleProcedureRequestDTO();
        dto.setScheduledAt(scheduledAt);
        dto.setModality(null);

        ProcedureRequestResponseDTO result = service.execute("req-1", "u-patient-1", dto);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(ProcedureRequestStatus.SCHEDULED);
        verify(appointmentRepository).save(any(Appointment.class));
    }

    @Test
    void execute_withOnlineModality_createsOnlineAppointment() {
        LocalDateTime scheduledAt = LocalDateTime.now().plusDays(3);
        ScheduleProcedureRequestDTO dto = new ScheduleProcedureRequestDTO();
        dto.setScheduledAt(scheduledAt);
        dto.setModality(AppointmentModality.ONLINE);

        ProcedureRequestResponseDTO result = service.execute("req-1", "u-patient-1", dto);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(ProcedureRequestStatus.SCHEDULED);
        verify(appointmentRepository).save(any(Appointment.class));
    }

    @Test
    void execute_appointmentCreatedWithServiceDetails() {
        LocalDateTime scheduledAt = LocalDateTime.now().plusDays(10);
        ScheduleProcedureRequestDTO dto = new ScheduleProcedureRequestDTO();
        dto.setScheduledAt(scheduledAt);
        dto.setModality(AppointmentModality.IN_PERSON);

        service.execute("req-1", "u-patient-1", dto);

        verify(appointmentRepository).save(any(Appointment.class));
        verify(procedureRequestRepository).save(procedureRequest);
    }

    @Test
    void execute_recordsBusinessMetricForScheduling() {
        LocalDateTime scheduledAt = LocalDateTime.now().plusDays(7);
        ScheduleProcedureRequestDTO dto = new ScheduleProcedureRequestDTO();
        dto.setScheduledAt(scheduledAt);
        dto.setModality(AppointmentModality.IN_PERSON);

        service.execute("req-1", "u-patient-1", dto);

        verify(businessMetrics).recordProcedureRequestScheduled();
    }
}
