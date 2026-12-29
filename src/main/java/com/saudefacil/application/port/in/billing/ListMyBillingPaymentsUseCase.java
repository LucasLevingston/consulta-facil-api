package com.saudefacil.application.port.in.billing;

import com.saudefacil.api.dto.billing.payment.BillingPaymentResponseDTO;

import java.util.List;

public interface ListMyBillingPaymentsUseCase {
    List<BillingPaymentResponseDTO> execute(String payerId);
}
