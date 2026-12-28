package com.saudefacil.application.port.in.seller;

import com.saudefacil.api.dto.seller.SellerResponseDTO;

import java.util.List;

public interface ListSellersUseCase {
    List<SellerResponseDTO> execute();
}
