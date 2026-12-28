package com.consultafacil.api.dto.appointment;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RescheduleAppointmentDTO {

    @NotNull(message = "New scheduled date is required")
    private LocalDateTime scheduledAt;

    private String reason;
}
