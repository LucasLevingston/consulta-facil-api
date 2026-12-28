package com.saudefacil.application.port.in.coupon;

import com.saudefacil.api.dto.coupon.CouponResponseDTO;
import com.saudefacil.api.dto.coupon.CreateCouponDTO;

public interface CreateCouponUseCase {
    CouponResponseDTO execute(CreateCouponDTO dto, String adminUserId);
}
