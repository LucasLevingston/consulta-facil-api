package com.saudefacil.application.port.in.coupon;

import com.saudefacil.api.dto.coupon.CouponResponseDTO;

import java.util.List;

public interface ListCouponsUseCase {
    List<CouponResponseDTO> execute();
}
