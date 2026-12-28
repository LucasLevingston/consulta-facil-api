package com.consultafacil.application.service.examrequest;

import com.consultafacil.api.dto.exam.ExamRequestResponseDTO;
import com.consultafacil.api.dto.exam.ReviewExamRequestDTO;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.ExamRequestStatus;
import com.consultafacil.domain.enums.ExamType;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import com.consultafacil.domain.port.out.StoragePort;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReviewExamServiceTest {

    @Mock
    private ExamRequestRepositoryPort examRequestRepository;

    @Mock
    private ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Mock
    private StoragePort storagePort;

    private ReviewExamService service;

    private User patientUser;
    private User professionalUser;
    private PatientProfile patient;
    private ProfessionalProfile professional;
    private Appointment appointment;
    private ExamRequest examRequest;

    @BeforeEach
    void setUp() {
        service = new ReviewExamService(examRequestRepository, professionalProfileRepository, storagePort);
        lenient().when(storagePort.resolveUrl(any())).thenAnswer(inv -> inv.getArgument(0));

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
        appointment.setScheduledAt(LocalDateTime.now().plusDays(1));

        examRequest = new ExamRequest();
        examRequest.setId("exam-1");
        examRequest.setAppointment(appointment);
        examRequest.setProfessional(professional);
        examRequest.setPatient(patient);
        examRequest.setExamName(ExamType.HEMOGRAMA_COMPLETO);
        examRequest.setInstructions("Fasting required");
        examRequest.setStatus(ExamRequestStatus.UPLOADED);
        examRequest.setFileUrl("https://example.com/exam.pdf");
        examRequest.setFileName("exam.pdf");
        examRequest.setCreatedAt(LocalDateTime.now());
        examRequest.setUpdatedAt(LocalDateTime.now());

        when(professionalProfileRepository.findByUserId("u-prof-1")).thenReturn(Optional.of(professional));
        when(examRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void execute_validReview_updatesExamStatusToReviewed() {
        ReviewExamRequestDTO dto = new ReviewExamRequestDTO();
        dto.setProfessionalNotes("All results are normal");

        when(examRequestRepository.findById("exam-1")).thenReturn(Optional.of(examRequest));

        ExamRequestResponseDTO result = service.execute("exam-1", "u-prof-1", dto);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(ExamRequestStatus.REVIEWED);
        assertThat(result.getProfessionalNotes()).isEqualTo("All results are normal");
        verify(examRequestRepository).save(examRequest);
    }

    @Test
    void execute_examNotFound_throwsResourceNotFoundException() {
        ReviewExamRequestDTO dto = new ReviewExamRequestDTO();
        dto.setProfessionalNotes("Notes");

        when(examRequestRepository.findById("invalid-exam")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("invalid-exam", "u-prof-1", dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ExamRequest");
    }

    @Test
    void execute_professionalNotFound_throwsResourceNotFoundException() {
        ReviewExamRequestDTO dto = new ReviewExamRequestDTO();
        dto.setProfessionalNotes("Notes");

        when(examRequestRepository.findById("exam-1")).thenReturn(Optional.of(examRequest));
        when(professionalProfileRepository.findByUserId("u-invalid")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("exam-1", "u-invalid", dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Professional profile not found");
    }

    @Test
    void execute_professionalDoesNotOwnExam_throwsBadRequestException() {
        ReviewExamRequestDTO dto = new ReviewExamRequestDTO();
        dto.setProfessionalNotes("Notes");

        ProfessionalProfile otherProfessional = new ProfessionalProfile();
        otherProfessional.setId("prof-2");
        User otherUser = User.builder().id("u-other").email("other@email.com").name("Dr. Other").password("x").role(UserRole.PROFESSIONAL).build();
        otherProfessional.setUser(otherUser);

        when(examRequestRepository.findById("exam-1")).thenReturn(Optional.of(examRequest));
        when(professionalProfileRepository.findByUserId("u-other")).thenReturn(Optional.of(otherProfessional));

        assertThatThrownBy(() -> service.execute("exam-1", "u-other", dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("can only review exam requests assigned to you");
    }

    @Test
    void execute_examNotInUploadedStatus_throwsBadRequestException() {
        ReviewExamRequestDTO dto = new ReviewExamRequestDTO();
        dto.setProfessionalNotes("Notes");

        examRequest.setStatus(ExamRequestStatus.PENDING);

        when(examRequestRepository.findById("exam-1")).thenReturn(Optional.of(examRequest));

        assertThatThrownBy(() -> service.execute("exam-1", "u-prof-1", dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only uploaded exam requests can be reviewed");
    }

    @Test
    void execute_withNullNotes_setsNullNotes() {
        ReviewExamRequestDTO dto = new ReviewExamRequestDTO();
        dto.setProfessionalNotes(null);

        when(examRequestRepository.findById("exam-1")).thenReturn(Optional.of(examRequest));

        ExamRequestResponseDTO result = service.execute("exam-1", "u-prof-1", dto);

        assertThat(result).isNotNull();
        assertThat(result.getProfessionalNotes()).isNull();
        verify(examRequestRepository).save(examRequest);
    }

    @Test
    void execute_mapsAllFieldsCorrectly() {
        ReviewExamRequestDTO dto = new ReviewExamRequestDTO();
        dto.setProfessionalNotes("Patient shows significant improvement");

        when(examRequestRepository.findById("exam-1")).thenReturn(Optional.of(examRequest));

        ExamRequestResponseDTO result = service.execute("exam-1", "u-prof-1", dto);

        assertThat(result.getId()).isEqualTo("exam-1");
        assertThat(result.getAppointmentId()).isEqualTo("appt-1");
        assertThat(result.getProfessionalId()).isEqualTo("prof-1");
        assertThat(result.getProfessionalName()).isEqualTo("Dr. Silva");
        assertThat(result.getPatientId()).isEqualTo("p-1");
        assertThat(result.getPatientName()).isEqualTo("João Patient");
        assertThat(result.getExamName()).isEqualTo(ExamType.HEMOGRAMA_COMPLETO);
        assertThat(result.getInstructions()).isEqualTo("Fasting required");
        assertThat(result.getStatus()).isEqualTo(ExamRequestStatus.REVIEWED);
        assertThat(result.getFileUrl()).isEqualTo("https://example.com/exam.pdf");
        assertThat(result.getFileName()).isEqualTo("exam.pdf");
    }
}
