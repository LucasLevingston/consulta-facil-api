package com.saudefacil.api.dto.appointment;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RateAppointmentDTO {
    @NotNull(message = "A nota em estrelas é obrigatória")
    @Min(value = 1, message = "A nota deve ser de no mínimo 1")
    @Max(value = 5, message = "A nota deve ser de no máximo 5")
    private Integer stars;

    private String comment;
}
