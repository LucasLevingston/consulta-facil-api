package com.saudefacil.application.port.in.commission;

import com.saudefacil.api.dto.billing.commission.ReferralCommissionDTO;

import java.math.BigDecimal;

public interface CreateCommissionUseCase {
    ReferralCommissionDTO execute(String referralId, String paymentId, BigDecimal amount, String referrerId);
}
