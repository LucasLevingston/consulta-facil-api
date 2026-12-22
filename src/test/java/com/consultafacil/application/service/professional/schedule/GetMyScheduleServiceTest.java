package com.consultafacil.application.service.professional.schedule;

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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetMyScheduleServiceTest {

    @Mock
    ProfessionalScheduleRepositoryPort scheduleRepository;

    @Mock
    ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Mock
    ProfessionalScheduleMapper mapper;

    GetMyScheduleService service;
    User professional;
    ProfessionalProfile professionalProfile;
    ProfessionalSchedule schedule1;
    ProfessionalSchedule schedule2;
    ProfessionalScheduleResponseDTO scheduleDto1;
    ProfessionalScheduleResponseDTO scheduleDto2;

    @BeforeEach
    void setUp() {
        service = new GetMyScheduleService(
                scheduleRepository,
                professionalProfileRepository,
                mapper
        );

        professional = User.builder()
                .id("user-professional")
                .name("Dr. Silva")
                .email("silva@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        professionalProfile = ProfessionalProfile.builder()
                .id("prof-1")
                .user(professional)
                .build();

        schedule1 = ProfessionalSchedule.builder()
                .id("schedule-1")
                .professional(professionalProfile)
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(17, 0))
                .consultationDurationMinutes(30)
                .breakBetweenConsultationsMinutes(10)
                .isActive(true)
                .build();

        schedule2 = ProfessionalSchedule.builder()
                .id("schedule-2")
                .professional(professionalProfile)
                .dayOfWeek("TUESDAY")
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(18, 0))
                .consultationDurationMinutes(45)
                .breakBetweenConsultationsMinutes(15)
                .isActive(true)
                .build();

        scheduleDto1 = ProfessionalScheduleResponseDTO.builder()
                .id("schedule-1")
                .professionalProfileId("prof-1")
                .dayOfWeek("MONDAY")
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(17, 0))
                .consultationDurationMinutes(30)
                .breakBetweenConsultationsMinutes(10)
                .isActive(true)
                .build();

        scheduleDto2 = ProfessionalScheduleResponseDTO.builder()
                .id("schedule-2")
                .professionalProfileId("prof-1")
                .dayOfWeek("TUESDAY")
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(18, 0))
                .consultationDurationMinutes(45)
                .breakBetweenConsultationsMinutes(15)
                .isActive(true)
                .build();
    }

    @Test
    void execute_userWithSchedules_returnsScheduleListSuccessfully() {
        when(professionalProfileRepository.findByUserId("user-professional")).thenReturn(Optional.of(professionalProfile));
        when(scheduleRepository.findByProfessionalId("prof-1")).thenReturn(Arrays.asList(schedule1, schedule2));
        when(mapper.toDTO(schedule1)).thenReturn(scheduleDto1);
        when(mapper.toDTO(schedule2)).thenReturn(scheduleDto2);

        List<ProfessionalScheduleResponseDTO> result = service.execute("user-professional");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo("schedule-1");
        assertThat(result.get(0).getDayOfWeek()).isEqualTo("MONDAY");
        assertThat(result.get(1).getId()).isEqualTo("schedule-2");
        assertThat(result.get(1).getDayOfWeek()).isEqualTo("TUESDAY");

        verify(professionalProfileRepository).findByUserId("user-professional");
        verify(scheduleRepository).findByProfessionalId("prof-1");
        verify(mapper).toDTO(schedule1);
        verify(mapper).toDTO(schedule2);
    }

    @Test
    void execute_userWithNoSchedules_returnsEmptyList() {
        when(professionalProfileRepository.findByUserId("user-professional")).thenReturn(Optional.of(professionalProfile));
        when(scheduleRepository.findByProfessionalId("prof-1")).thenReturn(Collections.emptyList());

        List<ProfessionalScheduleResponseDTO> result = service.execute("user-professional");

        assertThat(result).isEmpty();

        verify(professionalProfileRepository).findByUserId("user-professional");
        verify(scheduleRepository).findByProfessionalId("prof-1");
    }

    @Test
    void execute_professionalProfileNotFound_throwsResourceNotFoundException() {
        when(professionalProfileRepository.findByUserId("unknown-user")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown-user"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Professional profile not found");

        verify(professionalProfileRepository).findByUserId("unknown-user");
    }

    @Test
    void execute_userIdNull_throwsResourceNotFoundException() {
        when(professionalProfileRepository.findByUserId(null)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(null))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Professional profile not found");

        verify(professionalProfileRepository).findByUserId(null);
    }

    @Test
    void execute_singleSchedule_returnsListWithOneElement() {
        when(professionalProfileRepository.findByUserId("user-professional")).thenReturn(Optional.of(professionalProfile));
        when(scheduleRepository.findByProfessionalId("prof-1")).thenReturn(Arrays.asList(schedule1));
        when(mapper.toDTO(schedule1)).thenReturn(scheduleDto1);

        List<ProfessionalScheduleResponseDTO> result = service.execute("user-professional");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo("schedule-1");

        verify(professionalProfileRepository).findByUserId("user-professional");
        verify(scheduleRepository).findByProfessionalId("prof-1");
        verify(mapper).toDTO(schedule1);
    }
}
