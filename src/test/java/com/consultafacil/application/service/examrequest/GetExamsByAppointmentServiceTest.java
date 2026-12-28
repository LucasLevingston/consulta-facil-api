package com.consultafacil.application.service.examrequest;

import com.consultafacil.api.dto.exam.ExamRequestResponseDTO;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.ExamRequestStatus;
import com.consultafacil.domain.enums.ExamType;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.core.security.OwnershipValidator;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import com.consultafacil.domain.port.out.StoragePort;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GetExamsByAppointmentServiceTest {

    @Mock ExamRequestRepositoryPort examRequestRepository;
    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock UserRepositoryPort userRepository;
    @Mock StoragePort storagePort;
    @Spy OwnershipValidator ownershipValidator = new OwnershipValidator();

    GetExamsByAppointmentService service;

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
        service = new GetExamsByAppointmentService(
                examRequestRepository, appointmentRepository, userRepository, ownershipValidator, storagePort);
        when(storagePort.resolveUrl(anyString())).thenAnswer(inv -> inv.getArgument(0));
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
    }

    @Test
    void execute_noExams_returnsEmptyList() {
        when(examRequestRepository.findByAppointmentId("appt-1")).thenReturn(Collections.emptyList());

        List<ExamRequestResponseDTO> response = service.execute("appt-1", "u-patient-1");

        assertThat(response).isNotNull().isEmpty();
    }

    @Test
    void execute_singleExam_returnsExamDetails() {
        ExamRequest exam = new ExamRequest();
        exam.setId("exam-1");
        exam.setAppointment(appointment);
        exam.setPatient(patient);
        exam.setProfessional(professional);
        exam.setExamName(ExamType.HEMOGRAMA_COMPLETO);
        exam.setInstructions("Fasting required");
        exam.setStatus(ExamRequestStatus.PENDING);
        exam.setCreatedAt(LocalDateTime.now());
        exam.setUpdatedAt(LocalDateTime.now());

        when(examRequestRepository.findByAppointmentId("appt-1")).thenReturn(List.of(exam));

        List<ExamRequestResponseDTO> response = service.execute("appt-1", "u-patient-1");

        assertThat(response).hasSize(1);
        ExamRequestResponseDTO dto = response.get(0);
        assertThat(dto.getId()).isEqualTo("exam-1");
        assertThat(dto.getAppointmentId()).isEqualTo("appt-1");
        assertThat(dto.getExamName()).isEqualTo(ExamType.HEMOGRAMA_COMPLETO);
        assertThat(dto.getInstructions()).isEqualTo("Fasting required");
        assertThat(dto.getStatus()).isEqualTo(ExamRequestStatus.PENDING);
    }

    @Test
    void execute_multipleExams_returnsAllExams() {
        ExamRequest exam1 = new ExamRequest();
        exam1.setId("exam-1");
        exam1.setAppointment(appointment);
        exam1.setPatient(patient);
        exam1.setProfessional(professional);
        exam1.setExamName(ExamType.GLICEMIA_JEJUM);
        exam1.setInstructions("Morning collection");
        exam1.setStatus(ExamRequestStatus.PENDING);

        ExamRequest exam2 = new ExamRequest();
        exam2.setId("exam-2");
        exam2.setAppointment(appointment);
        exam2.setPatient(patient);
        exam2.setProfessional(professional);
        exam2.setExamName(ExamType.COLESTEROL_TOTAL);
        exam2.setInstructions("Fasting required");
        exam2.setStatus(ExamRequestStatus.UPLOADED);

        ExamRequest exam3 = new ExamRequest();
        exam3.setId("exam-3");
        exam3.setAppointment(appointment);
        exam3.setPatient(patient);
        exam3.setProfessional(professional);
        exam3.setExamName(ExamType.TSH);
        exam3.setInstructions("No prep");
        exam3.setStatus(ExamRequestStatus.REVIEWED);

        when(examRequestRepository.findByAppointmentId("appt-1")).thenReturn(Arrays.asList(exam1, exam2, exam3));

        List<ExamRequestResponseDTO> response = service.execute("appt-1", "u-patient-1");

        assertThat(response).hasSize(3);
        assertThat(response.get(0).getId()).isEqualTo("exam-1");
        assertThat(response.get(0).getStatus()).isEqualTo(ExamRequestStatus.PENDING);
        assertThat(response.get(1).getId()).isEqualTo("exam-2");
        assertThat(response.get(1).getStatus()).isEqualTo(ExamRequestStatus.UPLOADED);
        assertThat(response.get(2).getId()).isEqualTo("exam-3");
        assertThat(response.get(2).getStatus()).isEqualTo(ExamRequestStatus.REVIEWED);
    }

    @Test
    void execute_examWithFileDetails_returnsFileInformation() {
        ExamRequest exam = new ExamRequest();
        exam.setId("exam-1");
        exam.setAppointment(appointment);
        exam.setPatient(patient);
        exam.setProfessional(professional);
        exam.setExamName(ExamType.ELETROCARDIOGRAMA);
        exam.setInstructions("No prep");
        exam.setStatus(ExamRequestStatus.UPLOADED);
        exam.setFileUrl("https://s3.com/exam-1.pdf");
        exam.setFileName("eletro_2024.pdf");
        exam.setProfessionalNotes("Normal findings");

        when(examRequestRepository.findByAppointmentId("appt-1")).thenReturn(List.of(exam));

        List<ExamRequestResponseDTO> response = service.execute("appt-1", "u-patient-1");

        assertThat(response).hasSize(1);
        ExamRequestResponseDTO dto = response.get(0);
        assertThat(dto.getFileUrl()).isEqualTo("https://s3.com/exam-1.pdf");
        assertThat(dto.getFileName()).isEqualTo("eletro_2024.pdf");
        assertThat(dto.getProfessionalNotes()).isEqualTo("Normal findings");
    }

    @Test
    void execute_returnsPatientAndProfessionalDetails() {
        ExamRequest exam = new ExamRequest();
        exam.setId("exam-1");
        exam.setAppointment(appointment);
        exam.setPatient(patient);
        exam.setProfessional(professional);
        exam.setExamName(ExamType.RAIO_X);
        exam.setInstructions("Chest X-ray");
        exam.setStatus(ExamRequestStatus.PENDING);

        when(examRequestRepository.findByAppointmentId("appt-1")).thenReturn(List.of(exam));

        List<ExamRequestResponseDTO> response = service.execute("appt-1", "u-patient-1");

        assertThat(response).hasSize(1);
        ExamRequestResponseDTO dto = response.get(0);
        assertThat(dto.getPatientId()).isEqualTo("p-1");
        assertThat(dto.getPatientName()).isEqualTo("João Patient");
        assertThat(dto.getProfessionalId()).isEqualTo("prof-1");
        assertThat(dto.getProfessionalName()).isEqualTo("Dr. Silva");
    }

    @Test
    void execute_examsWithoutInstructions_returnsNullInstructions() {
        ExamRequest exam = new ExamRequest();
        exam.setId("exam-1");
        exam.setAppointment(appointment);
        exam.setPatient(patient);
        exam.setProfessional(professional);
        exam.setExamName(ExamType.ULTRASSONOGRAFIA);
        exam.setInstructions(null);
        exam.setStatus(ExamRequestStatus.PENDING);

        when(examRequestRepository.findByAppointmentId("appt-1")).thenReturn(List.of(exam));

        List<ExamRequestResponseDTO> response = service.execute("appt-1", "u-patient-1");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getInstructions()).isNull();
    }

    @Test
    void execute_examsWithTimestamps_returnsTimestampDetails() {
        LocalDateTime createdTime = LocalDateTime.of(2024, 1, 15, 10, 30);
        LocalDateTime updatedTime = LocalDateTime.of(2024, 1, 20, 14, 45);

        ExamRequest exam = new ExamRequest();
        exam.setId("exam-1");
        exam.setAppointment(appointment);
        exam.setPatient(patient);
        exam.setProfessional(professional);
        exam.setExamName(ExamType.HEMOGRAMA_COMPLETO);
        exam.setInstructions("Fasting");
        exam.setStatus(ExamRequestStatus.UPLOADED);
        exam.setCreatedAt(createdTime);
        exam.setUpdatedAt(updatedTime);

        when(examRequestRepository.findByAppointmentId("appt-1")).thenReturn(List.of(exam));

        List<ExamRequestResponseDTO> response = service.execute("appt-1", "u-patient-1");

        assertThat(response).hasSize(1);
        ExamRequestResponseDTO dto = response.get(0);
        assertThat(dto.getCreatedAt()).isEqualTo(createdTime);
        assertThat(dto.getUpdatedAt()).isEqualTo(updatedTime);
    }

    @Test
    void execute_issuingProfessional_returnsExams() {
        when(examRequestRepository.findByAppointmentId("appt-1")).thenReturn(Collections.emptyList());

        List<ExamRequestResponseDTO> response = service.execute("appt-1", "u-prof-1");

        assertThat(response).isEmpty();
    }

    @Test
    void execute_admin_returnsExams() {
        User admin = User.builder().id("u-admin").name("Admin").role(UserRole.ADMIN).build();
        when(userRepository.findById("u-admin")).thenReturn(Optional.of(admin));
        when(examRequestRepository.findByAppointmentId("appt-1")).thenReturn(Collections.emptyList());

        List<ExamRequestResponseDTO> response = service.execute("appt-1", "u-admin");

        assertThat(response).isEmpty();
    }

    @Test
    void execute_otherPatient_deniedAndNoExamsRead() {
        assertThatThrownBy(() -> service.execute("appt-1", "u-other-patient"))
                .isInstanceOf(AccessDeniedException.class);

        verify(examRequestRepository, never()).findByAppointmentId(anyString());
    }

    @Test
    void execute_otherProfessional_denied() {
        assertThatThrownBy(() -> service.execute("appt-1", "u-other-prof"))
                .isInstanceOf(AccessDeniedException.class);

        verify(examRequestRepository, never()).findByAppointmentId(anyString());
    }

    @Test
    void execute_appointmentNotFound_throwsNotFoundException() {
        when(appointmentRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("missing", "u-patient-1"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
