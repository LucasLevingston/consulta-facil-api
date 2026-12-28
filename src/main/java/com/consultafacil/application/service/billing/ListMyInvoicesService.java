package com.consultafacil.application.service.billing;

import com.consultafacil.api.dto.billing.invoice.InvoiceResponseDTO;
import com.consultafacil.application.port.in.billing.ListMyInvoicesUseCase;
import com.consultafacil.domain.port.out.billing.InvoiceRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListMyInvoicesService implements ListMyInvoicesUseCase {

    private final InvoiceRepositoryPort invoiceRepository;
    private final InvoiceMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<InvoiceResponseDTO> execute(String payerId) {
        return invoiceRepository.findByPayerId(payerId).stream().map(mapper::toDTO).toList();
    }
}
