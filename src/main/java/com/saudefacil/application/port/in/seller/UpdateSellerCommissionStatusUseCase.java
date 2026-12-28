package com.saudefacil.application.port.in.seller;

import com.saudefacil.api.dto.seller.SellerSaleResponseDTO;
import com.saudefacil.domain.enums.SellerSaleStatus;

public interface UpdateSellerCommissionStatusUseCase {
    SellerSaleResponseDTO execute(String saleId, SellerSaleStatus status);
}
