package com.saudefacil.application.port.in.billing;

import com.saudefacil.api.dto.billing.payment.BillingPaymentResponseDTO;
import com.saudefacil.api.dto.billing.payment.CreateBillingPaymentDTO;

public interface CreateBillingPaymentUseCase {
    BillingPaymentResponseDTO execute(CreateBillingPaymentDTO dto);
}
