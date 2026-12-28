package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.enums.AppointmentStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GetQueueServiceStatusTest extends GetQueueServiceTestBase {

    @Test
    void execute_includesCheckedInStatus() {
        LocalDateTime startOfDay = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        Appointment apt = Appointment.builder()
                .id("apt-1")
                .patient(patient)
                .professional(professional)
                .scheduledAt(startOfDay.plusHours(10))
                .status(AppointmentStatus.CHECKED_IN)
                .build();

        when(appointmentRepository.findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay))
                .thenReturn(List.of(apt));

        List<AppointmentResponseDTO> result = service.execute("patient-user-1", "ROLE_PATIENT");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo(AppointmentStatus.CHECKED_IN);
    }

    @Test
    void execute_includesInProgressStatus() {
        LocalDateTime startOfDay = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        Appointment apt = Appointment.builder()
                .id("apt-1")
                .patient(patient)
                .professional(professional)
                .scheduledAt(startOfDay.plusHours(10))
                .status(AppointmentStatus.IN_PROGRESS)
                .build();

        when(appointmentRepository.findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay))
                .thenReturn(List.of(apt));

        List<AppointmentResponseDTO> result = service.execute("patient-user-1", "ROLE_PATIENT");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo(AppointmentStatus.IN_PROGRESS);
    }

    @Test
    void execute_excludesCanceledStatus() {
        LocalDateTime startOfDay = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        // Service should only query for CHECKED_IN and IN_PROGRESS
        when(appointmentRepository.findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay))
                .thenReturn(Collections.emptyList());

        List<AppointmentResponseDTO> result = service.execute("patient-user-1", "ROLE_PATIENT");

        assertThat(result).isEmpty();
        verify(appointmentRepository).findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay);
    }

    @Test
    void execute_multipleAppointments_orderedByCheckedInAt() {
        LocalDateTime startOfDay = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        Appointment apt1 = Appointment.builder()
                .id("apt-1")
                .patient(patient)
                .professional(professional)
                .scheduledAt(startOfDay.plusHours(9))
                .checkedInAt(startOfDay.plusHours(9).plusMinutes(5))
                .status(AppointmentStatus.CHECKED_IN)
                .build();

        Appointment apt2 = Appointment.builder()
                .id("apt-2")
                .patient(patient)
                .professional(professional)
                .scheduledAt(startOfDay.plusHours(10))
                .checkedInAt(startOfDay.plusHours(10).plusMinutes(2))
                .status(AppointmentStatus.IN_PROGRESS)
                .build();

        Appointment apt3 = Appointment.builder()
                .id("apt-3")
                .patient(patient)
                .professional(professional)
                .scheduledAt(startOfDay.plusHours(11))
                .checkedInAt(startOfDay.plusHours(11).plusMinutes(1))
                .status(AppointmentStatus.CHECKED_IN)
                .build();

        // Assuming repository returns them already ordered
        when(appointmentRepository.findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay))
                .thenReturn(List.of(apt1, apt2, apt3));

        List<AppointmentResponseDTO> result = service.execute("patient-user-1", "ROLE_PATIENT");

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getId()).isEqualTo("apt-1");
        assertThat(result.get(1).getId()).isEqualTo("apt-2");
        assertThat(result.get(2).getId()).isEqualTo("apt-3");
    }

    @Test
    void execute_handlesNullSpecialty() {
        LocalDateTime startOfDay = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        ProfessionalProfile profNoSpecialty = ProfessionalProfile.builder()
                .id("professional-2")
                .user(professionalUser)
                .specialty(null)
                .build();

        Appointment apt = Appointment.builder()
                .id("apt-1")
                .patient(patient)
                .professional(profNoSpecialty)
                .scheduledAt(startOfDay.plusHours(10))
                .status(AppointmentStatus.CHECKED_IN)
                .build();

        when(appointmentRepository.findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay))
                .thenReturn(List.of(apt));

        List<AppointmentResponseDTO> result = service.execute("patient-user-1", "ROLE_PATIENT");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSpecialty()).isNull();
    }
}
