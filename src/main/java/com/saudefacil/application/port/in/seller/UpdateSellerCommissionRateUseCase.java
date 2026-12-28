package com.saudefacil.application.port.in.seller;

import com.saudefacil.api.dto.seller.SellerResponseDTO;

import java.math.BigDecimal;

public interface UpdateSellerCommissionRateUseCase {
    SellerResponseDTO execute(String sellerId, BigDecimal commissionRate);
}
