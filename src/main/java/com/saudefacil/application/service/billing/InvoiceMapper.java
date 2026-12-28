package com.saudefacil.application.service.billing;

import com.saudefacil.api.dto.billing.invoice.InvoiceResponseDTO;
import com.saudefacil.domain.entity.Invoice;
import org.springframework.stereotype.Component;

@Component
public class InvoiceMapper {

    public InvoiceResponseDTO toDTO(Invoice i) {
        return InvoiceResponseDTO.builder()
                .id(i.getId())
                .paymentId(i.getPayment().getId())
                .invoiceNumber(i.getInvoiceNumber())
                .pdfUrl(i.getPdfUrl())
                .hostedUrl(i.getHostedUrl())
                .createdAt(i.getCreatedAt())
                .build();
    }
}
