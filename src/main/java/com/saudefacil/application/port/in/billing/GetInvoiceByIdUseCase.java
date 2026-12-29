package com.saudefacil.application.port.in.billing;

import com.saudefacil.api.dto.billing.invoice.InvoiceResponseDTO;

public interface GetInvoiceByIdUseCase {

    InvoiceResponseDTO execute(String id);
}
