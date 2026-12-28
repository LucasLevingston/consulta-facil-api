package com.saudefacil.api.dto.appointment;

import com.saudefacil.domain.enums.AppointmentModality;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SetModalityDTO {
    @NotNull
    private AppointmentModality modality;
    private String meetLink;
}
