package com.saudefacil.application.port.in.seller;

import com.saudefacil.api.dto.seller.SellerDashboardDTO;

public interface GetSellerDashboardUseCase {
    SellerDashboardDTO execute(String userId);
}
