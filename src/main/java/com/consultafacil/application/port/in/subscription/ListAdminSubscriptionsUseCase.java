package com.consultafacil.application.port.in.subscription;

import com.consultafacil.api.dto.subscription.AdminSubscriptionResponseDTO;

import java.util.List;

public interface ListAdminSubscriptionsUseCase {
    List<AdminSubscriptionResponseDTO> execute();
}
