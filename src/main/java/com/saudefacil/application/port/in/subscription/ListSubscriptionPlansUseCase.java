package com.saudefacil.application.port.in.subscription;

import com.saudefacil.api.dto.subscription.SubscriptionPlanInfoDTO;
import java.util.List;

public interface ListSubscriptionPlansUseCase {
    List<SubscriptionPlanInfoDTO> execute();
}
