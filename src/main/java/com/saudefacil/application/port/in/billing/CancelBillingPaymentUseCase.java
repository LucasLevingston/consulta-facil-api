package com.saudefacil.application.port.in.billing;

import com.saudefacil.api.dto.billing.payment.BillingPaymentResponseDTO;

public interface CancelBillingPaymentUseCase {
    BillingPaymentResponseDTO execute(String id);
}
