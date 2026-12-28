package com.saudefacil.application.port.in.procedurerequest;

import com.saudefacil.api.dto.procedurerequest.ProcedureRequestResponseDTO;

public interface CancelProcedureRequestUseCase {

    ProcedureRequestResponseDTO execute(String requestId, String userId);
}
