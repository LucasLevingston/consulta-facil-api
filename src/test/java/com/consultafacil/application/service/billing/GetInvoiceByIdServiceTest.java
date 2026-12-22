package com.consultafacil.application.service.billing;

import com.consultafacil.api.dto.billing.invoice.InvoiceResponseDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.BillingPayment;
import com.consultafacil.domain.entity.Invoice;
import com.consultafacil.domain.enums.BillingPaymentStatus;
import com.consultafacil.domain.enums.OwnerType;
import com.consultafacil.domain.enums.PaymentType;
import com.consultafacil.domain.port.out.billing.InvoiceRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetInvoiceByIdServiceTest {

    @Mock
    private InvoiceRepositoryPort invoiceRepository;

    @Mock
    private InvoiceMapper mapper;

    private GetInvoiceByIdService service;

    @BeforeEach
    void setUp() {
        service = new GetInvoiceByIdService(invoiceRepository, mapper);
    }

    @Test
    void execute_returnsMappedInvoice_whenFound() {
        String invoiceId = "inv-123";
        LocalDateTime createdAt = LocalDateTime.now();

        BillingPayment payment = BillingPayment.builder()
                .id("pay-456")
                .paymentType(PaymentType.CONSULTATION)
                .referenceId("appt-789")
                .amount(new BigDecimal("100.00"))
                .status(BillingPaymentStatus.PAID)
                .createdAt(createdAt)
                .build();

        Invoice invoice = Invoice.builder()
                .id(invoiceId)
                .payment(payment)
                .invoiceNumber("INV-2024-001")
                .pdfUrl("https://example.com/invoices/inv-123.pdf")
                .hostedUrl("https://example.com/invoices/view/inv-123")
                .createdAt(createdAt)
                .build();

        InvoiceResponseDTO expectedDTO = InvoiceResponseDTO.builder()
                .id(invoiceId)
                .paymentId("pay-456")
                .invoiceNumber("INV-2024-001")
                .pdfUrl("https://example.com/invoices/inv-123.pdf")
                .hostedUrl("https://example.com/invoices/view/inv-123")
                .createdAt(createdAt)
                .build();

        when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(invoice));
        when(mapper.toDTO(invoice)).thenReturn(expectedDTO);

        InvoiceResponseDTO result = service.execute(invoiceId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(invoiceId);
        assertThat(result.getInvoiceNumber()).isEqualTo("INV-2024-001");
        assertThat(result.getPaymentId()).isEqualTo("pay-456");
        assertThat(result.getPdfUrl()).isEqualTo("https://example.com/invoices/inv-123.pdf");
        assertThat(result.getHostedUrl()).isEqualTo("https://example.com/invoices/view/inv-123");

        verify(invoiceRepository).findById(invoiceId);
        verify(mapper).toDTO(invoice);
    }

    @Test
    void execute_throwsResourceNotFoundException_whenInvoiceNotFound() {
        String invoiceId = "nonexistent-inv";

        when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(invoiceId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Invoice")
                .hasMessageContaining(invoiceId);

        verify(invoiceRepository).findById(invoiceId);
    }

    @Test
    void execute_mapsAllFieldsCorrectly() {
        String invoiceId = "inv-detailed";
        LocalDateTime createdAt = LocalDateTime.of(2024, 2, 20, 14, 45, 30);

        BillingPayment payment = BillingPayment.builder()
                .id("pay-detailed-123")
                .paymentType(PaymentType.EXAM)
                .referenceId("service-456")
                .amount(new BigDecimal("250.75"))
                .status(BillingPaymentStatus.PAID)
                .createdAt(createdAt)
                .build();

        Invoice invoice = Invoice.builder()
                .id(invoiceId)
                .payment(payment)
                .invoiceNumber("INV-2024-00042")
                .pdfUrl("https://cdn.example.com/documents/invoices/inv-detailed.pdf")
                .hostedUrl("https://portal.example.com/invoices/inv-detailed")
                .createdAt(createdAt)
                .build();

        InvoiceResponseDTO expectedDTO = InvoiceResponseDTO.builder()
                .id(invoiceId)
                .paymentId("pay-detailed-123")
                .invoiceNumber("INV-2024-00042")
                .pdfUrl("https://cdn.example.com/documents/invoices/inv-detailed.pdf")
                .hostedUrl("https://portal.example.com/invoices/inv-detailed")
                .createdAt(createdAt)
                .build();

        when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(invoice));
        when(mapper.toDTO(invoice)).thenReturn(expectedDTO);

        InvoiceResponseDTO result = service.execute(invoiceId);

        assertThat(result.getId()).isEqualTo(invoiceId);
        assertThat(result.getPaymentId()).isEqualTo("pay-detailed-123");
        assertThat(result.getInvoiceNumber()).isEqualTo("INV-2024-00042");
        assertThat(result.getPdfUrl()).isEqualTo("https://cdn.example.com/documents/invoices/inv-detailed.pdf");
        assertThat(result.getHostedUrl()).isEqualTo("https://portal.example.com/invoices/inv-detailed");
        assertThat(result.getCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    void execute_throwsResourceNotFoundException_withCorrectMessage() {
        String invoiceId = "missing-id";

        when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(invoiceId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Invoice")
                .hasMessageContaining("missing-id");
    }
}
