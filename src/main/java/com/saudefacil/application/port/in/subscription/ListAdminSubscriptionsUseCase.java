package com.saudefacil.application.port.in.subscription;

import com.saudefacil.api.dto.subscription.AdminSubscriptionResponseDTO;

import java.util.List;

public interface ListAdminSubscriptionsUseCase {
    List<AdminSubscriptionResponseDTO> execute();
}
