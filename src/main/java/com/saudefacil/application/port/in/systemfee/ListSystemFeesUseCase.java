package com.saudefacil.application.port.in.systemfee;

import com.saudefacil.api.dto.billing.systemfee.SystemFeeResponseDTO;

import java.util.List;

public interface ListSystemFeesUseCase {

    List<SystemFeeResponseDTO> execute();
}
