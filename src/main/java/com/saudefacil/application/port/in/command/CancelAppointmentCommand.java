package com.saudefacil.application.port.in.command;

public record CancelAppointmentCommand(
        String appointmentId,
        String authenticatedUserId,
        String cancellationReason
) {}
