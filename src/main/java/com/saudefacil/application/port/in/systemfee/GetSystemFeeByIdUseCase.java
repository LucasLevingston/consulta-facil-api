package com.saudefacil.application.port.in.systemfee;

import com.saudefacil.api.dto.billing.systemfee.SystemFeeResponseDTO;

public interface GetSystemFeeByIdUseCase {

    SystemFeeResponseDTO execute(String id);
}
