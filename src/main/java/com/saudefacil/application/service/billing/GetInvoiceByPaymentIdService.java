package com.saudefacil.application.service.billing;

import com.saudefacil.api.dto.billing.invoice.InvoiceResponseDTO;
import com.saudefacil.application.port.in.billing.GetInvoiceByPaymentIdUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.port.out.billing.InvoiceRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetInvoiceByPaymentIdService implements GetInvoiceByPaymentIdUseCase {

    private final InvoiceRepositoryPort invoiceRepository;
    private final InvoiceMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponseDTO execute(String paymentId) {
        return invoiceRepository.findByPaymentId(paymentId)
                .map(mapper::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", paymentId));
    }
}
