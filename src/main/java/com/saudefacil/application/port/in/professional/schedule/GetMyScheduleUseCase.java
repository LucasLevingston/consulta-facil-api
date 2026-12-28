package com.saudefacil.application.port.in.professional.schedule;

import com.saudefacil.api.dto.schedule.ProfessionalScheduleResponseDTO;

import java.util.List;

public interface GetMyScheduleUseCase {
    List<ProfessionalScheduleResponseDTO> execute(String userId);
}
