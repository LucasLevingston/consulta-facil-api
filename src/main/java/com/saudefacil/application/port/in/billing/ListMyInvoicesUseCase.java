package com.saudefacil.application.port.in.billing;

import com.saudefacil.api.dto.billing.invoice.InvoiceResponseDTO;

import java.util.List;

public interface ListMyInvoicesUseCase {

    List<InvoiceResponseDTO> execute(String payerId);
}
