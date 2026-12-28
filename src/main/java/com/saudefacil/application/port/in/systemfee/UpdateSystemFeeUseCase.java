package com.saudefacil.application.port.in.systemfee;

import com.saudefacil.api.dto.billing.systemfee.SystemFeeResponseDTO;
import com.saudefacil.api.dto.billing.systemfee.UpdateSystemFeeDTO;

public interface UpdateSystemFeeUseCase {

    SystemFeeResponseDTO execute(String id, UpdateSystemFeeDTO dto);
}
