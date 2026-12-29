package com.saudefacil.application.port.in.seller;

import com.saudefacil.api.dto.seller.SellerResponseDTO;

public interface GetSellerUseCase {
    SellerResponseDTO execute(String sellerId);
}
