package com.consultafacil.application.service.appointment;

import java.time.LocalDateTime;

/**
 * @param durationMinutes      null to use the professional's schedule / default duration
 * @param ignoredAppointmentId appointment being moved (reschedule), or null
 */
public record BookingSlot(
        String professionalId,
        LocalDateTime start,
        Integer durationMinutes,
        String ignoredAppointmentId
) {}
