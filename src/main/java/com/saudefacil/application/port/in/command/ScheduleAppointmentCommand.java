package com.saudefacil.application.port.in.command;

import com.saudefacil.domain.enums.AppointmentModality;
import com.saudefacil.domain.enums.PaymentMethod;

import java.time.LocalDateTime;

public record ScheduleAppointmentCommand(
        String userId,
        String professionalId,
        LocalDateTime scheduledAt,
        String reason,
        String notes,
        AppointmentModality modality,
        String serviceId,
        PaymentMethod chosenPaymentMethod
) {}
