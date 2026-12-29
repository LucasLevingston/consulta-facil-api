package com.saudefacil.application.port.in.seller;

import com.saudefacil.api.dto.seller.SellerResponseDTO;

public interface DeactivateSellerUseCase {
    SellerResponseDTO execute(String sellerId);
}
