package com.consultafacil.application.port.in.billing;

import com.consultafacil.api.dto.billing.invoice.InvoiceResponseDTO;

import java.util.List;

public interface ListMyInvoicesUseCase {

    List<InvoiceResponseDTO> execute(String payerId);
}
