package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.BusySlotDTO;

import java.time.LocalDate;
import java.util.List;

public interface GetBusySlotsUseCase {

    List<BusySlotDTO> execute(String professionalId, LocalDate from, LocalDate to);
}
