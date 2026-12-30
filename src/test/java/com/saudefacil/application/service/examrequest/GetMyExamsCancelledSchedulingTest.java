package com.saudefacil.application.service.examrequest;

import com.saudefacil.domain.entity.*;
import com.saudefacil.domain.enums.ExamRequestStatus;
import com.saudefacil.domain.enums.ExamSchedulingStatus;
import com.saudefacil.domain.enums.ExamType;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.StoragePort;
import com.saudefacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** A cancelled booking keeps its row, but the request is PENDING again: its lab and time must not be listed. */
@ExtendWith(MockitoExtension.class)
class GetMyExamsCancelledSchedulingTest {

    @Mock ExamRequestRepositoryPort examRequestRepository;
    @Mock UserRepositoryPort userRepository;
    @Mock StoragePort storagePort;

    @InjectMocks GetMyExamsService service;

    User patientUser;
    ExamRequest examRequest;
    ExamLab lab;

    @BeforeEach
    void setUp() {
        patientUser = User.builder().id("u-patient").email("p@email.com").name("João")
                .password("x").role(UserRole.PATIENT).build();

        PatientProfile patientProfile = new PatientProfile();
        patientProfile.setId("pp-1");
        patientProfile.setUser(patientUser);

        ProfessionalProfile professionalProfile = new ProfessionalProfile();
        professionalProfile.setId("prof-1");
        professionalProfile.setUser(User.builder().id("u-prof").email("d@email.com").name("Ana")
                .password("x").role(UserRole.PROFESSIONAL).build());

        Appointment appointment = new Appointment();
        appointment.setId("appt-1");

        lab = ExamLab.builder().id("lab-1").name("Lab Saúde").address("Rua A, 100").phone("111").build();

        examRequest = ExamRequest.builder()
                .id("exam-1")
                .appointment(appointment)
                .professional(professionalProfile)
                .patient(patientProfile)
                .examName(ExamType.HEMOGRAMA_COMPLETO)
                .status(ExamRequestStatus.PENDING)
                .build();

        when(userRepository.findById("u-patient")).thenReturn(Optional.of(patientUser));
        when(examRequestRepository.findByPatientUserId("u-patient")).thenReturn(List.of(examRequest));
    }

    @Test
    void execute_cancelledBooking_doesNotExposeLabOrTime() {
        examRequest.setScheduling(ExamScheduling.builder()
                .id("sched-1")
                .examRequest(examRequest)
                .examLab(lab)
                .scheduledDate(LocalDate.of(2027, 1, 10))
                .scheduledTime(LocalTime.of(9, 0))
                .status(ExamSchedulingStatus.CANCELLED)
                .build());

        var dto = service.execute("u-patient", null).get(0);

        assertThat(dto.getStatus()).isEqualTo(ExamRequestStatus.PENDING);
        assertThat(dto.getSchedulingId()).isNull();
        assertThat(dto.getScheduledAt()).isNull();
        assertThat(dto.getLabName()).isNull();
        assertThat(dto.getLabAddress()).isNull();
        assertThat(dto.getLabPhone()).isNull();
    }

    @Test
    void execute_activeBooking_exposesLabAndTime() {
        examRequest.setStatus(ExamRequestStatus.SCHEDULED);
        examRequest.setScheduling(ExamScheduling.builder()
                .id("sched-1")
                .examRequest(examRequest)
                .examLab(lab)
                .scheduledDate(LocalDate.of(2027, 1, 10))
                .scheduledTime(LocalTime.of(9, 0))
                .status(ExamSchedulingStatus.SCHEDULED)
                .build());

        var dto = service.execute("u-patient", null).get(0);

        assertThat(dto.getSchedulingId()).isEqualTo("sched-1");
        assertThat(dto.getScheduledAt()).isEqualTo(LocalDate.of(2027, 1, 10).atTime(9, 0));
        assertThat(dto.getLabName()).isEqualTo("Lab Saúde");
        assertThat(dto.getLabAddress()).isEqualTo("Rua A, 100");
        assertThat(dto.getLabPhone()).isEqualTo("111");
    }
}
