package com.saudefacil.application.port.in.billing;

import com.saudefacil.api.dto.billing.payment.BillingPaymentResponseDTO;

import java.util.List;

public interface ListAllBillingPaymentsUseCase {
    List<BillingPaymentResponseDTO> execute();
}
