package com.saudefacil.application.port.in.seller;

import com.saudefacil.api.dto.seller.SellerResponseDTO;

public interface ActivateSellerUseCase {
    SellerResponseDTO execute(String sellerId);
}
