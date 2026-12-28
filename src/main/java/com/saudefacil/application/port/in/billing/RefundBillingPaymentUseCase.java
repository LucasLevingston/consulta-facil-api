package com.saudefacil.application.port.in.billing;

import com.saudefacil.api.dto.billing.payment.BillingPaymentResponseDTO;

public interface RefundBillingPaymentUseCase {
    BillingPaymentResponseDTO execute(String id);
}
