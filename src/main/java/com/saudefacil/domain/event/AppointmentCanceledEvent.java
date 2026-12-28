package com.saudefacil.domain.event;

import com.saudefacil.domain.enums.AppointmentModality;

import java.time.LocalDateTime;

public record AppointmentCanceledEvent(
        String eventId,
        String appointmentId,
        String patientId,
        String patientName,
        String patientEmail,
        String patientPhone,
        String professionalId,
        String professionalName,
        String professionalEmail,
        String professionalPhone,
        LocalDateTime scheduledAt,
        AppointmentModality modality,
        String cancellationReason,
        boolean emailNotificationsEnabled,
        String occurredAt
) {}
