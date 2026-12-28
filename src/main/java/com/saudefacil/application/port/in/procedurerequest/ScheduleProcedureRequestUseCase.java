package com.saudefacil.application.port.in.procedurerequest;

import com.saudefacil.api.dto.procedurerequest.ProcedureRequestResponseDTO;
import com.saudefacil.api.dto.procedurerequest.ScheduleProcedureRequestDTO;

public interface ScheduleProcedureRequestUseCase {

    ProcedureRequestResponseDTO execute(String requestId, String patientUserId,
                                        ScheduleProcedureRequestDTO dto);
}
