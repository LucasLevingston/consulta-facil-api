package com.saudefacil.application.port.in.subscription;

import com.saudefacil.api.dto.subscription.SubscriptionResponseDTO;

import java.util.Optional;

public interface GetMySubscriptionUseCase {
    Optional<SubscriptionResponseDTO> execute(String userId);
}
