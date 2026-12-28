package com.consultafacil.api.dto.appointment;

import java.time.LocalDateTime;

/** Occupied time of a professional. Carries no patient data on purpose. */
public record BusySlotDTO(LocalDateTime scheduledAt, int durationMinutes) {}
