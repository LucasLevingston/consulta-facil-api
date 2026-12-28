package com.saudefacil.application.port.in.coupon;

import com.saudefacil.api.dto.billing.coupon.CouponValidationResultDTO;

import java.math.BigDecimal;

public interface ValidateCouponUsageUseCase {
    CouponValidationResultDTO execute(String code, String userId, BigDecimal amount);
}
