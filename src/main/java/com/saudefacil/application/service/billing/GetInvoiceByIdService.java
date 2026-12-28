package com.saudefacil.application.service.billing;

import com.saudefacil.api.dto.billing.invoice.InvoiceResponseDTO;
import com.saudefacil.application.port.in.billing.GetInvoiceByIdUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.port.out.billing.InvoiceRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetInvoiceByIdService implements GetInvoiceByIdUseCase {

    private final InvoiceRepositoryPort invoiceRepository;
    private final InvoiceMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponseDTO execute(String id) {
        return invoiceRepository.findById(id)
                .map(mapper::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", id));
    }
}
