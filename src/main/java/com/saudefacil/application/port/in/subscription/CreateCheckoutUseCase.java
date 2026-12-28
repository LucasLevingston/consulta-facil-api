package com.saudefacil.application.port.in.subscription;

import com.saudefacil.api.dto.subscription.CheckoutResponseDTO;

public interface CreateCheckoutUseCase {
    CheckoutResponseDTO execute(String userId, String planId, String referralSlug, String couponCode);
}
