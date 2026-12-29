package com.saudefacil.application.port.in.procedurerequest;

import com.saudefacil.api.dto.procedurerequest.ProcedureRequestResponseDTO;

import java.util.List;

public interface GetProfessionalProcedureRequestsUseCase {

    List<ProcedureRequestResponseDTO> execute(String professionalUserId);
}
