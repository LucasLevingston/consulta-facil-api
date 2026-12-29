package com.saudefacil.application.port.in.coupon;

import com.saudefacil.api.dto.billing.coupon.CouponUsageResponseDTO;

import java.util.List;

public interface GetAllCouponUsagesUseCase {
    List<CouponUsageResponseDTO> execute();
}
