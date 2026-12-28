package com.saudefacil.application.port.in.clinic;

import com.saudefacil.api.dto.receptionist.ReceptionistResponseDTO;

import java.util.List;

public interface GetClinicReceptionistsUseCase {

    List<ReceptionistResponseDTO> execute(String clinicId, String requestingUserId);
}
