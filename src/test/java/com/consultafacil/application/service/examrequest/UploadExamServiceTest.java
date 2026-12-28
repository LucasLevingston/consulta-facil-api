package com.consultafacil.application.service.examrequest;

import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.ExamRequestStatus;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.consultafacil.domain.port.out.StoragePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import com.consultafacil.domain.enums.ExamType;

import java.util.Optional;
import com.consultafacil.domain.enums.ExamType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.consultafacil.domain.enums.ExamType;

@ExtendWith(MockitoExtension.class)
class UploadExamServiceTest {

    @Mock ExamRequestRepositoryPort examRequestRepository;
    @Mock PatientProfileRepositoryPort patientProfileRepository;
    @Mock StoragePort storagePort;

    @org.mockito.Spy com.consultafacil.core.security.FileContentValidator fileValidator;

    @InjectMocks UploadExamService service;

    User user;
    PatientProfile patientProfile;
    Appointment appointment;
    ProfessionalProfile professional;
    ExamRequest examRequest;

    @BeforeEach
    void setUp() {
        user = User.builder().id("u-1").email("p@email.com").name("João").password("x").role(UserRole.PATIENT).build();
        patientProfile = new PatientProfile();
        patientProfile.setId("pp-1");
        patientProfile.setUser(user);

        User profUser = User.builder().id("u-2").email("dr@email.com").name("Dra. Ana").password("x").role(UserRole.PROFESSIONAL).build();
        professional = new ProfessionalProfile();
        professional.setId("prof-1");
        professional.setUser(profUser);

        appointment = new Appointment();
        appointment.setId("appt-1");
        appointment.setPatient(patientProfile);
        appointment.setProfessional(professional);

        examRequest = ExamRequest.builder()
                .id("exam-1")
                .appointment(appointment)
                .professional(professional)
                .patient(patientProfile)
                .examName(ExamType.HEMOGRAMA_COMPLETO)
                .status(ExamRequestStatus.PENDING)
                .build();

        lenient().when(examRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void execute_validUpload_setsStatusUploaded() throws Exception {
        when(examRequestRepository.findById("exam-1")).thenReturn(Optional.of(examRequest));
        when(patientProfileRepository.findByUserId("u-1")).thenReturn(Optional.of(patientProfile));
        when(storagePort.upload(any(), anyString(), anyString(), anyString())).thenReturn("https://s3/exam.pdf");
        when(storagePort.resolveUrl(any())).thenAnswer(inv -> inv.getArgument(0));

        var file = new MockMultipartFile("file", "exam.pdf", "application/pdf", "%PDF-1.7 content".getBytes());
        var result = service.execute("exam-1", "u-1", file);

        assertThat(result.getStatus()).isEqualTo(ExamRequestStatus.UPLOADED);
        assertThat(result.getFileUrl()).isEqualTo("https://s3/exam.pdf");
    }

    @Test
    void execute_examNotFound_throwsNotFound() {
        when(examRequestRepository.findById("bad-id")).thenReturn(Optional.empty());
        var file = new MockMultipartFile("file", "exam.pdf", "application/pdf", "%PDF-1.7".getBytes());

        assertThatThrownBy(() -> service.execute("bad-id", "u-1", file))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void execute_patientNotFound_throwsNotFound() {
        when(examRequestRepository.findById("exam-1")).thenReturn(Optional.of(examRequest));
        when(patientProfileRepository.findByUserId("bad-user")).thenReturn(Optional.empty());
        var file = new MockMultipartFile("file", "exam.pdf", "application/pdf", "%PDF-1.7".getBytes());

        assertThatThrownBy(() -> service.execute("exam-1", "bad-user", file))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void execute_wrongPatient_throwsBadRequest() {
        PatientProfile otherPatient = new PatientProfile();
        otherPatient.setId("pp-other");
        when(examRequestRepository.findById("exam-1")).thenReturn(Optional.of(examRequest));
        when(patientProfileRepository.findByUserId("other-user")).thenReturn(Optional.of(otherPatient));
        var file = new MockMultipartFile("file", "exam.pdf", "application/pdf", "%PDF-1.7".getBytes());

        assertThatThrownBy(() -> service.execute("exam-1", "other-user", file))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("own exam requests");
    }

    @Test
    void execute_alreadyReviewed_throwsBadRequest() {
        examRequest.setStatus(ExamRequestStatus.REVIEWED);
        when(examRequestRepository.findById("exam-1")).thenReturn(Optional.of(examRequest));
        when(patientProfileRepository.findByUserId("u-1")).thenReturn(Optional.of(patientProfile));
        var file = new MockMultipartFile("file", "exam.pdf", "application/pdf", "%PDF-1.7".getBytes());

        assertThatThrownBy(() -> service.execute("exam-1", "u-1", file))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("reviewed");
    }

    @Test
    void execute_validUpload_callsStorageWithCorrectFolder() throws Exception {
        when(examRequestRepository.findById("exam-1")).thenReturn(Optional.of(examRequest));
        when(patientProfileRepository.findByUserId("u-1")).thenReturn(Optional.of(patientProfile));
        when(storagePort.upload(any(), anyString(), anyString(), anyString())).thenReturn("https://s3/exam.pdf");

        var file = new MockMultipartFile("file", "exam.pdf", "application/pdf", "%PDF-1.7".getBytes());
        service.execute("exam-1", "u-1", file);

        verify(storagePort).upload(any(), anyString(), anyString(), org.mockito.ArgumentMatchers.eq("exams"));
    }

    @Test
    void execute_storageDisabled_keepsExamPending() {
        when(examRequestRepository.findById("exam-1")).thenReturn(Optional.of(examRequest));
        when(patientProfileRepository.findByUserId("u-1")).thenReturn(Optional.of(patientProfile));
        when(storagePort.upload(any(), anyString(), anyString(), anyString())).thenReturn("");
        var file = new MockMultipartFile("file", "exam.pdf", "application/pdf", "%PDF-1.7".getBytes());

        assertThatThrownBy(() -> service.execute("exam-1", "u-1", file))
                .isInstanceOf(com.consultafacil.core.exception.ServiceUnavailableException.class);
        assertThat(examRequest.getStatus()).isEqualTo(ExamRequestStatus.PENDING);
    }

    @Test
    void execute_fileThatIsNotPdfOrImage_isRejectedWhateverItDeclares() {
        when(examRequestRepository.findById("exam-1")).thenReturn(Optional.of(examRequest));
        when(patientProfileRepository.findByUserId("u-1")).thenReturn(Optional.of(patientProfile));
        var file = new MockMultipartFile("file", "exam.pdf", "application/pdf", "<html></html>".getBytes());

        assertThatThrownBy(() -> service.execute("exam-1", "u-1", file))
                .isInstanceOf(BadRequestException.class);
        verify(storagePort, org.mockito.Mockito.never()).upload(any(), anyString(), anyString(), anyString());
        assertThat(examRequest.getStatus()).isEqualTo(ExamRequestStatus.PENDING);
    }
}
