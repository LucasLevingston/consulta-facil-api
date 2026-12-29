package com.saudefacil.application.port.in.subscription;

import com.saudefacil.api.dto.subscription.PlanCreditPreviewDTO;

public interface PreviewPlanCreditUseCase {
    PlanCreditPreviewDTO execute(String userId, String requestedPlan, String couponCode);
}
