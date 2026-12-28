package com.saudefacil.application.port.in.seller;

import com.saudefacil.api.dto.seller.SellerSaleResponseDTO;

import java.util.List;

public interface GetSellerCommissionsUseCase {
    List<SellerSaleResponseDTO> execute(String sellerId);
}
