package com.consultafacil.application.service.professional.schedule;

import com.consultafacil.api.dto.schedule.ProfessionalScheduleResponseDTO;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.ProfessionalSchedule;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.professional.schedule.ProfessionalScheduleRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetProfessionalScheduleServiceTest {

    @Mock
    ProfessionalScheduleRepositoryPort scheduleRepository;

    @Mock
    ProfessionalScheduleMapper mapper;

    GetProfessionalScheduleService service;

    User professional;
    ProfessionalProfile profile;

    @BeforeEach
    void setUp() {
        service = new GetProfessionalScheduleService(scheduleRepository, mapper);

        professional = User.builder()
                .id("prof-1")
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
    void execute_withSchedules_returnsListOfDTOs() {
        ProfessionalSchedule schedule1 = ProfessionalSchedule.builder()
                .id("sched-1")
                .professional(profile)
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(17, 0))
                .consultationDurationMinutes(30)
                .breakBetweenConsultationsMinutes(10)
                .isActive(true)
                .build();

        ProfessionalSchedule schedule2 = ProfessionalSchedule.builder()
                .id("sched-2")
                .professional(profile)
                .dayOfWeek("TUESDAY")
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(18, 0))
                .consultationDurationMinutes(30)
                .breakBetweenConsultationsMinutes(10)
                .isActive(true)
                .build();

        ProfessionalScheduleResponseDTO dto1 = ProfessionalScheduleResponseDTO.builder()
                .id("sched-1")
                .professionalProfileId("profile-1")
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(17, 0))
                .consultationDurationMinutes(30)
                .breakBetweenConsultationsMinutes(10)
                .isActive(true)
                .build();

        ProfessionalScheduleResponseDTO dto2 = ProfessionalScheduleResponseDTO.builder()
                .id("sched-2")
                .professionalProfileId("profile-1")
                .dayOfWeek("TUESDAY")
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(18, 0))
                .consultationDurationMinutes(30)
                .breakBetweenConsultationsMinutes(10)
                .isActive(true)
                .build();

        when(scheduleRepository.findByProfessionalId("profile-1")).thenReturn(List.of(schedule1, schedule2));
        when(mapper.toDTO(schedule1)).thenReturn(dto1);
        when(mapper.toDTO(schedule2)).thenReturn(dto2);

        List<ProfessionalScheduleResponseDTO> result = service.execute("profile-1");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo("sched-1");
        assertThat(result.get(1).getId()).isEqualTo("sched-2");
    }

    @Test
    void execute_emptySchedule_returnsEmptyList() {
        when(scheduleRepository.findByProfessionalId("profile-empty")).thenReturn(List.of());

        List<ProfessionalScheduleResponseDTO> result = service.execute("profile-empty");

        assertThat(result).isEmpty();
    }

    @Test
    void execute_singleSchedule_returnsSingleDTO() {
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

        ProfessionalScheduleResponseDTO dto = ProfessionalScheduleResponseDTO.builder()
                .id("sched-1")
                .professionalProfileId("profile-1")
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(17, 0))
                .consultationDurationMinutes(30)
                .breakBetweenConsultationsMinutes(10)
                .isActive(true)
                .build();

        when(scheduleRepository.findByProfessionalId("profile-1")).thenReturn(List.of(schedule));
        when(mapper.toDTO(schedule)).thenReturn(dto);

        List<ProfessionalScheduleResponseDTO> result = service.execute("profile-1");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getDayOfWeek()).isEqualTo("MONDAY");
    }

    @Test
    void execute_inactiveSchedule_mapsCorrectly() {
        ProfessionalSchedule schedule = ProfessionalSchedule.builder()
                .id("sched-1")
                .professional(profile)
                .dayOfWeek("WEDNESDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(12, 0))
                .consultationDurationMinutes(45)
                .breakBetweenConsultationsMinutes(15)
                .isActive(false)
                .build();

        ProfessionalScheduleResponseDTO dto = ProfessionalScheduleResponseDTO.builder()
                .id("sched-1")
                .professionalProfileId("profile-1")
                .dayOfWeek("WEDNESDAY")
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(12, 0))
                .consultationDurationMinutes(45)
                .breakBetweenConsultationsMinutes(15)
                .isActive(false)
                .build();

        when(scheduleRepository.findByProfessionalId("profile-1")).thenReturn(List.of(schedule));
        when(mapper.toDTO(schedule)).thenReturn(dto);

        List<ProfessionalScheduleResponseDTO> result = service.execute("profile-1");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getIsActive()).isFalse();
    }
}
