package com.saudefacil.application.port.in.billing;

import com.saudefacil.api.dto.billing.invoice.InvoiceResponseDTO;

public interface GetInvoiceByPaymentIdUseCase {

    InvoiceResponseDTO execute(String paymentId);
}
