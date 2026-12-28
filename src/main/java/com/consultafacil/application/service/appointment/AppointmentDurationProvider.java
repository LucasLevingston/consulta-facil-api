package com.consultafacil.application.service.appointment;

import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.entity.ProfessionalSchedule;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class AppointmentDurationProvider {

    /** Explicit duration, else the one of the professional's schedule on that weekday, else the default. */
    public int resolve(Integer explicitMinutes, LocalDateTime start, List<ProfessionalSchedule> schedules) {
        if (explicitMinutes != null) {
            return explicitMinutes;
        }
        return schedules.stream()
                .filter(s -> start.getDayOfWeek().name().equalsIgnoreCase(s.getDayOfWeek()))
                .map(ProfessionalSchedule::getConsultationDurationMinutes)
                .findFirst()
                .orElse(AppointmentConstants.DEFAULT_DURATION_MINUTES);
    }

    public int resolve(Appointment appointment, List<ProfessionalSchedule> schedules) {
        Integer explicit = appointment.getDurationMinutes();
        if (explicit == null && appointment.getService() != null) {
            explicit = appointment.getService().getDurationMinutes();
        }
        return resolve(explicit, appointment.getScheduledAt(), schedules);
    }
}
