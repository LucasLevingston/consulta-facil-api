package com.saudefacil.application.port.in.commission;

import com.saudefacil.api.dto.billing.commission.ReferralCommissionDTO;

import java.util.List;

public interface GetAllCommissionsUseCase {
    List<ReferralCommissionDTO> execute();
}
