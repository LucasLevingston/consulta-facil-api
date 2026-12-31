package com.saudefacil.api.dto.appointment;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RescheduleAppointmentDTO {

    @NotNull(message = "A nova data do agendamento é obrigatória")
    private LocalDateTime scheduledAt;

    private String reason;
}
