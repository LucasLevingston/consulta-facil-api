package com.consultafacil.application.service.professional.schedule;

import com.consultafacil.api.dto.schedule.CreateProfessionalScheduleDTO;
import com.consultafacil.api.dto.schedule.ProfessionalScheduleResponseDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.ProfessionalSchedule;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.consultafacil.domain.port.out.professional.schedule.ProfessionalScheduleRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SaveMyScheduleServiceTest {

    @Mock
    ProfessionalScheduleRepositoryPort scheduleRepository;

    @Mock
    ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Mock
    ProfessionalScheduleMapper mapper;

    SaveMyScheduleService service;

    User professional;
    ProfessionalProfile profile;

    @BeforeEach
    void setUp() {
        service = new SaveMyScheduleService(scheduleRepository, professionalProfileRepository, mapper,
                new ScheduleInputValidator());

        professional = User.builder()
                .id("user-1")
                .name("Dr. Silva")
                .email("silva@e.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        profile = ProfessionalProfile.builder()
                .id("profile-1")
                .user(professional)
                .build();
    }

    @Test
    void execute_newSchedule_createsAndReturnsDTO() {
        CreateProfessionalScheduleDTO dto = CreateProfessionalScheduleDTO.builder()
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(17, 0))
                .consultationDurationMinutes(30)
                .breakBetweenConsultationsMinutes(10)
                .isActive(true)
                .build();

        ProfessionalSchedule schedule = ProfessionalSchedule.builder()
                .id("sched-1")
                .professional(profile)
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(17, 0))
                .consultationDurationMinutes(30)
                .breakBetweenConsultationsMinutes(10)
                .isActive(true)
                .build();

        ProfessionalScheduleResponseDTO responseDTO = ProfessionalScheduleResponseDTO.builder()
                .id("sched-1")
                .professionalProfileId("profile-1")
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(17, 0))
                .consultationDurationMinutes(30)
                .breakBetweenConsultationsMinutes(10)
                .isActive(true)
                .build();

        when(professionalProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(profile));
        when(scheduleRepository.findByProfessionalIdAndDayOfWeek("profile-1", "MONDAY")).thenReturn(Optional.empty());
        when(scheduleRepository.save(any(ProfessionalSchedule.class))).thenReturn(schedule);
        when(mapper.toDTO(schedule)).thenReturn(responseDTO);

        List<ProfessionalScheduleResponseDTO> result = service.execute("user-1", List.of(dto));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo("sched-1");
        verify(scheduleRepository).save(any(ProfessionalSchedule.class));
    }

    @Test
    void execute_updateExistingSchedule_updatesAndReturnsDTO() {
        CreateProfessionalScheduleDTO dto = CreateProfessionalScheduleDTO.builder()
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(18, 0))
                .consultationDurationMinutes(45)
                .breakBetweenConsultationsMinutes(15)
                .isActive(true)
                .build();

        ProfessionalSchedule existingSchedule = ProfessionalSchedule.builder()
                .id("sched-1")
                .professional(profile)
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(17, 0))
                .consultationDurationMinutes(30)
                .breakBetweenConsultationsMinutes(10)
                .isActive(true)
                .build();

        ProfessionalScheduleResponseDTO responseDTO = ProfessionalScheduleResponseDTO.builder()
                .id("sched-1")
                .professionalProfileId("profile-1")
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(18, 0))
                .consultationDurationMinutes(45)
                .breakBetweenConsultationsMinutes(15)
                .isActive(true)
                .build();

        when(professionalProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(profile));
        when(scheduleRepository.findByProfessionalIdAndDayOfWeek("profile-1", "MONDAY")).thenReturn(Optional.of(existingSchedule));
        when(scheduleRepository.save(any(ProfessionalSchedule.class))).thenReturn(existingSchedule);
        when(mapper.toDTO(existingSchedule)).thenReturn(responseDTO);

        List<ProfessionalScheduleResponseDTO> result = service.execute("user-1", List.of(dto));

        assertThat(result).hasSize(1);
        assertThat(existingSchedule.getStartTime()).isEqualTo(LocalTime.of(9, 0));
        assertThat(existingSchedule.getConsultationDurationMinutes()).isEqualTo(45);
        verify(scheduleRepository).save(any(ProfessionalSchedule.class));
    }

    @Test
    void execute_multipleSchedules_createsAllAndReturnsAll() {
        CreateProfessionalScheduleDTO dto1 = CreateProfessionalScheduleDTO.builder()
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(17, 0))
                .consultationDurationMinutes(30)
                .build();

        CreateProfessionalScheduleDTO dto2 = CreateProfessionalScheduleDTO.builder()
                .dayOfWeek("TUESDAY")
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(18, 0))
                .consultationDurationMinutes(30)
                .build();

        ProfessionalSchedule schedule1 = ProfessionalSchedule.builder()
                .id("sched-1")
                .professional(profile)
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(17, 0))
                .consultationDurationMinutes(30)
                .build();

        ProfessionalSchedule schedule2 = ProfessionalSchedule.builder()
                .id("sched-2")
                .professional(profile)
                .dayOfWeek("TUESDAY")
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(18, 0))
                .consultationDurationMinutes(30)
                .build();

        ProfessionalScheduleResponseDTO responseDTO1 = ProfessionalScheduleResponseDTO.builder()
                .id("sched-1")
                .professionalProfileId("profile-1")
                .dayOfWeek("MONDAY")
                .build();

        ProfessionalScheduleResponseDTO responseDTO2 = ProfessionalScheduleResponseDTO.builder()
                .id("sched-2")
                .professionalProfileId("profile-1")
                .dayOfWeek("TUESDAY")
                .build();

        when(professionalProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(profile));
        when(scheduleRepository.findByProfessionalIdAndDayOfWeek("profile-1", "MONDAY")).thenReturn(Optional.empty());
        when(scheduleRepository.findByProfessionalIdAndDayOfWeek("profile-1", "TUESDAY")).thenReturn(Optional.empty());
        when(scheduleRepository.save(any(ProfessionalSchedule.class)))
                .thenReturn(schedule1)
                .thenReturn(schedule2);
        when(mapper.toDTO(schedule1)).thenReturn(responseDTO1);
        when(mapper.toDTO(schedule2)).thenReturn(responseDTO2);

        List<ProfessionalScheduleResponseDTO> result = service.execute("user-1", List.of(dto1, dto2));

        assertThat(result).hasSize(2);
    }

    @Test
    void execute_professionalProfileNotFound_throwsResourceNotFoundException() {
        CreateProfessionalScheduleDTO dto = CreateProfessionalScheduleDTO.builder()
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(17, 0))
                .build();

        when(professionalProfileRepository.findByUserId("unknown-user")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown-user", List.of(dto)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Professional profile not found");
    }

    @Test
    void execute_optionalFieldsNull_savedWithoutErrors() {
        CreateProfessionalScheduleDTO dto = CreateProfessionalScheduleDTO.builder()
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(17, 0))
                .consultationDurationMinutes(null)
                .breakBetweenConsultationsMinutes(null)
                .isActive(null)
                .build();

        ProfessionalSchedule schedule = ProfessionalSchedule.builder()
                .id("sched-1")
                .professional(profile)
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(17, 0))
                .build();

        ProfessionalScheduleResponseDTO responseDTO = ProfessionalScheduleResponseDTO.builder()
                .id("sched-1")
                .professionalProfileId("profile-1")
                .dayOfWeek("MONDAY")
                .build();

        when(professionalProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(profile));
        when(scheduleRepository.findByProfessionalIdAndDayOfWeek("profile-1", "MONDAY")).thenReturn(Optional.empty());
        when(scheduleRepository.save(any(ProfessionalSchedule.class))).thenReturn(schedule);
        when(mapper.toDTO(schedule)).thenReturn(responseDTO);

        List<ProfessionalScheduleResponseDTO> result = service.execute("user-1", List.of(dto));

        assertThat(result).hasSize(1);
        verify(scheduleRepository).save(any(ProfessionalSchedule.class));
    }

    @Test
    void execute_rejectsInputThatWouldBreakTheAgenda_andSavesNothing() {
        when(professionalProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(profile));

        List<CreateProfessionalScheduleDTO> invalid = List.of(
                day("SEGUNDA", 8, 17, 30, 0),
                day("MONDAY", 17, 8, 30, 0),
                day("MONDAY", 8, 17, 0, 0),
                day("MONDAY", 8, 17, -30, 0),
                day("MONDAY", 8, 17, 481, 0),
                day("MONDAY", 8, 17, 30, -1));

        for (CreateProfessionalScheduleDTO dto : invalid) {
            assertThatThrownBy(() -> service.execute("user-1", List.of(dto)))
                    .isInstanceOf(com.consultafacil.core.exception.BadRequestException.class);
        }
        verify(scheduleRepository, org.mockito.Mockito.never()).save(any());
    }

    private CreateProfessionalScheduleDTO day(String day, int start, int end, int duration, int pause) {
        return CreateProfessionalScheduleDTO.builder()
                .dayOfWeek(day)
                .startTime(LocalTime.of(start, 0))
                .endTime(LocalTime.of(end, 0))
                .consultationDurationMinutes(duration)
                .breakBetweenConsultationsMinutes(pause)
                .isActive(true)
                .build();
    }
}
