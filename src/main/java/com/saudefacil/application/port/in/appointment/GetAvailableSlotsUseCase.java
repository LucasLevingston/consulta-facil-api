package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.examlab.AvailableSlotDTO;

import java.time.LocalDate;
import java.util.List;

public interface GetAvailableSlotsUseCase {
    List<AvailableSlotDTO> execute(String examLabId, LocalDate date);
}
