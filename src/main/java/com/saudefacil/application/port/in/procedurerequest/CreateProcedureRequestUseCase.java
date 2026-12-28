package com.saudefacil.application.port.in.procedurerequest;

import com.saudefacil.api.dto.procedurerequest.CreateProcedureRequestDTO;
import com.saudefacil.api.dto.procedurerequest.ProcedureRequestResponseDTO;

public interface CreateProcedureRequestUseCase {

    ProcedureRequestResponseDTO execute(String professionalUserId, CreateProcedureRequestDTO dto);
}
