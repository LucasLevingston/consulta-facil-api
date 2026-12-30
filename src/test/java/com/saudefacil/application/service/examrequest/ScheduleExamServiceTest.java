package com.saudefacil.application.service.examrequest;

import com.saudefacil.api.dto.examscheduling.ScheduleExamDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.*;
import com.saudefacil.domain.enums.ExamRequestStatus;
import com.saudefacil.domain.enums.ExamSchedulingStatus;
import com.saudefacil.domain.port.out.examlab.ExamLabRepositoryPort;
import com.saudefacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.saudefacil.domain.port.out.examrequest.ExamSchedulingRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.saudefacil.domain.enums.ExamType;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import com.saudefacil.domain.enums.ExamType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import com.saudefacil.domain.enums.ExamType;

@ExtendWith(MockitoExtension.class)
class ScheduleExamServiceTest {

    @Mock ExamRequestRepositoryPort examRequestRepository;
    @Mock ExamLabRepositoryPort examLabRepository;
    @Mock ExamSchedulingRepositoryPort examSchedulingRepository;

    @Mock ExamSlotValidator slotValidator;

    @InjectMocks ScheduleExamService service;

    User patientUser;
    PatientProfile patientProfile;
    ProfessionalProfile professionalProfile;
    ExamRequest examRequest;
    ExamLab examLab;
    ScheduleExamDTO dto;
    LocalDate date;
    LocalTime time;

    @BeforeEach
    void setUp() {
        patientUser = User.builder().id("u-patient").name("João").email("p@email.com")
                .password("x").build();

        patientProfile = new PatientProfile();
        patientProfile.setId("pp-1");
        patientProfile.setUser(patientUser);

        professionalProfile = new ProfessionalProfile();
        professionalProfile.setId("prof-1");

        examRequest = ExamRequest.builder()
                .id("exam-1")
                .patient(patientProfile)
                .professional(professionalProfile)
                .examName(ExamType.HEMOGRAMA_COMPLETO)
                .status(ExamRequestStatus.PENDING)
                .build();

        examLab = ExamLab.builder()
                .id("lab-1")
                .name("Lab Saúde")
                .address("Rua A, 100")
                .city("João Pessoa")
                .phone("(83) 9999-0000")
                .status("ACTIVE")
                .build();

        date = LocalDate.of(2026, 7, 1);
        time = LocalTime.of(9, 0);

        dto = new ScheduleExamDTO();
        dto.setExamRequestId("exam-1");
        dto.setExamLabId("lab-1");
        dto.setScheduledDate(date);
        dto.setScheduledTime(time);
    }

    @Test
    void execute_success_createsSchedulingAndUpdatesStatus() {
        when(examRequestRepository.findByIdForUpdate("exam-1")).thenReturn(Optional.of(examRequest));
        when(examLabRepository.findByIdForUpdate("lab-1")).thenReturn(Optional.of(examLab));
        when(examSchedulingRepository.findByExamLabIdAndScheduledDate("lab-1", date)).thenReturn(List.of());
        when(examSchedulingRepository.save(any())).thenAnswer(inv -> {
            ExamScheduling s = inv.getArgument(0);
            s = ExamScheduling.builder()
                    .id("sched-1")
                    .examRequest(s.getExamRequest())
                    .examLab(s.getExamLab())
                    .scheduledDate(s.getScheduledDate())
                    .scheduledTime(s.getScheduledTime())
                    .status(ExamSchedulingStatus.SCHEDULED)
                    .build();
            return s;
        });
        when(examRequestRepository.save(any())).thenReturn(examRequest);

        var result = service.execute("u-patient", dto);

        assertThat(result.getId()).isEqualTo("sched-1");
        assertThat(result.getExamLabName()).isEqualTo("Lab Saúde");
        assertThat(result.getScheduledDate()).isEqualTo(date);
        assertThat(result.getScheduledTime()).isEqualTo(time);
        assertThat(result.getStatus()).isEqualTo(ExamSchedulingStatus.SCHEDULED);
        verify(examRequestRepository).save(argThat(r -> r.getStatus() == ExamRequestStatus.SCHEDULED));
    }

    @Test
    void execute_duplicateSubmit_examAlreadyScheduledAfterLock_savesNothing() {
        examRequest.setStatus(ExamRequestStatus.SCHEDULED);
        when(examRequestRepository.findByIdForUpdate("exam-1")).thenReturn(Optional.of(examRequest));

        assertThatThrownBy(() -> service.execute("u-patient", dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already scheduled");

        verify(examSchedulingRepository, never()).save(any());
        verify(examRequestRepository, never()).findById(anyString());
    }

    @Test
    void execute_examRequestNotFound_throwsResourceNotFoundException() {
        when(examRequestRepository.findByIdForUpdate("bad-id")).thenReturn(Optional.empty());
        dto.setExamRequestId("bad-id");

        assertThatThrownBy(() -> service.execute("u-patient", dto))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void execute_wrongPatient_throwsBadRequestException() {
        when(examRequestRepository.findByIdForUpdate("exam-1")).thenReturn(Optional.of(examRequest));

        assertThatThrownBy(() -> service.execute("other-user", dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not belong");
    }

    @Test
    void execute_alreadyScheduled_throwsBadRequestException() {
        examRequest.setStatus(ExamRequestStatus.SCHEDULED);
        when(examRequestRepository.findByIdForUpdate("exam-1")).thenReturn(Optional.of(examRequest));

        assertThatThrownBy(() -> service.execute("u-patient", dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already scheduled");
    }

    @Test
    void execute_slotTaken_throwsBadRequestException() {
        ExamScheduling existing = ExamScheduling.builder()
                .id("sched-existing")
                .examLab(examLab)
                .scheduledDate(date)
                .scheduledTime(time)
                .status(ExamSchedulingStatus.SCHEDULED)
                .build();

        when(examRequestRepository.findByIdForUpdate("exam-1")).thenReturn(Optional.of(examRequest));
        when(examLabRepository.findByIdForUpdate("lab-1")).thenReturn(Optional.of(examLab));
        when(examSchedulingRepository.findByExamLabIdAndScheduledDate("lab-1", date))
                .thenReturn(List.of(existing));

        assertThatThrownBy(() -> service.execute("u-patient", dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("no longer available");
    }

    @Test
    void execute_examLabNotFound_throwsResourceNotFoundException() {
        when(examRequestRepository.findByIdForUpdate("exam-1")).thenReturn(Optional.of(examRequest));
        when(examLabRepository.findByIdForUpdate("lab-1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("u-patient", dto))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void execute_rebookingCancelledExam_reusesTheSameRow() {
        ExamScheduling cancelled = ExamScheduling.builder()
                .id("sched-old").examRequest(examRequest).status(ExamSchedulingStatus.CANCELLED).build();
        when(examRequestRepository.findByIdForUpdate("exam-1")).thenReturn(Optional.of(examRequest));
        when(examLabRepository.findByIdForUpdate("lab-1")).thenReturn(Optional.of(examLab));
        when(examSchedulingRepository.findByExamRequestId("exam-1")).thenReturn(List.of(cancelled));
        when(examSchedulingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = service.execute("u-patient", dto);

        assertThat(result.getId()).isEqualTo("sched-old");
        assertThat(result.getStatus()).isEqualTo(ExamSchedulingStatus.SCHEDULED);
        assertThat(result.getScheduledTime()).isEqualTo(time);
    }

    @Test
    void execute_examWithResult_cannotBeScheduledAgain() {
        examRequest.setStatus(ExamRequestStatus.UPLOADED);
        when(examRequestRepository.findByIdForUpdate("exam-1")).thenReturn(Optional.of(examRequest));

        assertThatThrownBy(() -> service.execute("u-patient", dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only pending");
        verify(examSchedulingRepository, never()).save(any());
    }

    @Test
    void execute_slotNotOffered_savesNothing() {
        when(examRequestRepository.findByIdForUpdate("exam-1")).thenReturn(Optional.of(examRequest));
        when(examLabRepository.findByIdForUpdate("lab-1")).thenReturn(Optional.of(examLab));
        doThrow(new BadRequestException("The lab does not offer this time slot"))
                .when(slotValidator).validate("lab-1", date, time);

        assertThatThrownBy(() -> service.execute("u-patient", dto))
                .isInstanceOf(BadRequestException.class);
        verify(examSchedulingRepository, never()).save(any());
    }
}
