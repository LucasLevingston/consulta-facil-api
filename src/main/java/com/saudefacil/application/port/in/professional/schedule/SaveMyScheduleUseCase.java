package com.saudefacil.application.port.in.professional.schedule;

import com.saudefacil.api.dto.schedule.CreateProfessionalScheduleDTO;
import com.saudefacil.api.dto.schedule.ProfessionalScheduleResponseDTO;

import java.util.List;

public interface SaveMyScheduleUseCase {
    List<ProfessionalScheduleResponseDTO> execute(String userId, List<CreateProfessionalScheduleDTO> dtos);
}
