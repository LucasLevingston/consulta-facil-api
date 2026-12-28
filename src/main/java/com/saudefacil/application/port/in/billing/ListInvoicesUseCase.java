package com.saudefacil.application.port.in.billing;

import com.saudefacil.api.dto.billing.invoice.InvoiceResponseDTO;

import java.util.List;

public interface ListInvoicesUseCase {

    List<InvoiceResponseDTO> execute();
}
