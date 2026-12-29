package com.saudefacil.application.port.in.coupon;

import com.saudefacil.api.dto.coupon.CouponResponseDTO;
import com.saudefacil.api.dto.coupon.UpdateCouponDTO;

public interface UpdateCouponUseCase {
    CouponResponseDTO execute(String id, UpdateCouponDTO dto);
}
