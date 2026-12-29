package com.saudefacil.application.port.in.coupon;

import com.saudefacil.api.dto.billing.coupon.CouponUsageResponseDTO;

import java.util.List;

public interface GetUserCouponHistoryUseCase {
    List<CouponUsageResponseDTO> execute(String userId);
}
