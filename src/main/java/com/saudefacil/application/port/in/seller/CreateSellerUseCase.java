package com.saudefacil.application.port.in.seller;

import com.saudefacil.api.dto.seller.CreateSellerDTO;
import com.saudefacil.api.dto.seller.SellerResponseDTO;

public interface CreateSellerUseCase {
    SellerResponseDTO execute(CreateSellerDTO dto);
}
