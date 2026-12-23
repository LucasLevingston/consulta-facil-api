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
class GetInvoiceByPaymentIdServiceTest {

    @Mock
    private InvoiceRepositoryPort invoiceRepository;

    @Mock
    private InvoiceMapper mapper;

    private GetInvoiceByPaymentIdService service;

    @BeforeEach
    void setUp() {
        service = new GetInvoiceByPaymentIdService(invoiceRepository, mapper);
    }

    @Test
    void execute_returnsInvoiceDTO_whenInvoiceFoundByPaymentId() {
        String paymentId = "pay-123";
        LocalDateTime now = LocalDateTime.now();

        BillingPayment payment = BillingPayment.builder()
                .id(paymentId)
                .paymentType(PaymentType.CONSULTATION)
                .referenceId("appt-456")
                .ownerType(OwnerType.DOCTOR)
                .ownerId("prof-789")
                .amount(new BigDecimal("150.00"))
                .systemFee(new BigDecimal("3.75"))
                .gatewayFee(new BigDecimal("3.00"))
                .netAmount(new BigDecimal("143.25"))
                .currency("BRL")
                .paymentMethod("CREDIT_CARD")
                .gateway("MERCADO_PAGO")
                .gatewayPaymentId("mp-999")
                .status(BillingPaymentStatus.PAID)
                .payerId("payer-111")
                .payerName("John Doe")
                .payerEmail("john@example.com")
                .description("Appointment payment")
                .paidAt(now)
                .createdAt(now)
                .build();

        Invoice invoice = Invoice.builder()
                .id("inv-001")
                .payment(payment)
                .invoiceNumber("INV-2024-001")
                .pdfUrl("https://storage.example.com/invoices/inv-001.pdf")
                .hostedUrl("https://invoice.example.com/inv-001")
                .createdAt(now)
                .build();

        InvoiceResponseDTO expectedDTO = InvoiceResponseDTO.builder()
                .id("inv-001")
                .paymentId(paymentId)
                .invoiceNumber("INV-2024-001")
                .pdfUrl("https://storage.example.com/invoices/inv-001.pdf")
                .hostedUrl("https://invoice.example.com/inv-001")
                .createdAt(now)
                .build();

        when(invoiceRepository.findByPaymentId(paymentId)).thenReturn(Optional.of(invoice));
        when(mapper.toDTO(invoice)).thenReturn(expectedDTO);

        InvoiceResponseDTO result = service.execute(paymentId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("inv-001");
        assertThat(result.getPaymentId()).isEqualTo(paymentId);
        assertThat(result.getInvoiceNumber()).isEqualTo("INV-2024-001");
        assertThat(result.getPdfUrl()).isEqualTo("https://storage.example.com/invoices/inv-001.pdf");
        assertThat(result.getHostedUrl()).isEqualTo("https://invoice.example.com/inv-001");
        assertThat(result.getCreatedAt()).isEqualTo(now);

        verify(invoiceRepository).findByPaymentId(paymentId);
        verify(mapper).toDTO(invoice);
    }

    @Test
    void execute_throwsResourceNotFoundException_whenInvoiceNotFoundByPaymentId() {
        String paymentId = "nonexistent-pay-123";

        when(invoiceRepository.findByPaymentId(paymentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(paymentId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Invoice")
                .hasMessageContaining(paymentId);

        verify(invoiceRepository).findByPaymentId(paymentId);
    }

    @Test
    void execute_throwsResourceNotFoundException_whenPaymentIdIsNull() {
        String paymentId = null;

        when(invoiceRepository.findByPaymentId(paymentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(paymentId))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(invoiceRepository).findByPaymentId(paymentId);
    }

    @Test
    void execute_mapsAllFieldsCorrectly() {
        String paymentId = "pay-detailed";
        LocalDateTime createdAt = LocalDateTime.of(2024, 1, 15, 10, 30, 0);

        BillingPayment payment = BillingPayment.builder()
                .id(paymentId)
                .paymentType(PaymentType.EXAM)
                .referenceId("service-123")
                .ownerType(OwnerType.LABORATORY)
                .ownerId("clinic-456")
                .amount(new BigDecimal("500.50"))
                .systemFee(new BigDecimal("12.51"))
                .gatewayFee(new BigDecimal("10.01"))
                .netAmount(new BigDecimal("477.98"))
                .currency("BRL")
                .paymentMethod("DEBIT_CARD")
                .gateway("MERCADO_PAGO")
                .gatewayPaymentId("mp-777")
                .status(BillingPaymentStatus.PENDING)
                .payerId("customer-888")
                .payerName("Jane Smith")
                .payerEmail("jane@example.com")
                .description("Service payment")
                .paidAt(null)
                .createdAt(createdAt)
                .build();

        Invoice invoice = Invoice.builder()
                .id("inv-detailed")
                .payment(payment)
                .invoiceNumber("INV-2024-999")
                .pdfUrl("https://storage.example.com/invoices/inv-detailed.pdf")
                .hostedUrl("https://invoice.example.com/inv-detailed")
                .createdAt(createdAt)
                .build();

        InvoiceResponseDTO expectedDTO = InvoiceResponseDTO.builder()
                .id("inv-detailed")
                .paymentId(paymentId)
                .invoiceNumber("INV-2024-999")
                .pdfUrl("https://storage.example.com/invoices/inv-detailed.pdf")
                .hostedUrl("https://invoice.example.com/inv-detailed")
                .createdAt(createdAt)
                .build();

        when(invoiceRepository.findByPaymentId(paymentId)).thenReturn(Optional.of(invoice));
        when(mapper.toDTO(invoice)).thenReturn(expectedDTO);

        InvoiceResponseDTO result = service.execute(paymentId);

        assertThat(result.getId()).isEqualTo("inv-detailed");
        assertThat(result.getPaymentId()).isEqualTo(paymentId);
        assertThat(result.getInvoiceNumber()).isEqualTo("INV-2024-999");
        assertThat(result.getPdfUrl()).isEqualTo("https://storage.example.com/invoices/inv-detailed.pdf");
        assertThat(result.getHostedUrl()).isEqualTo("https://invoice.example.com/inv-detailed");
        assertThat(result.getCreatedAt()).isEqualTo(createdAt);

        verify(invoiceRepository).findByPaymentId(paymentId);
        verify(mapper).toDTO(invoice);
    }

    @Test
    void execute_handlesNullUrlFields() {
        String paymentId = "pay-minimal";
        LocalDateTime now = LocalDateTime.now();

        BillingPayment payment = BillingPayment.builder()
                .id(paymentId)
                .paymentType(PaymentType.CONSULTATION)
                .referenceId("ref-123")
                .ownerType(OwnerType.DOCTOR)
                .ownerId("doc-123")
                .amount(new BigDecimal("100.00"))
                .systemFee(new BigDecimal("2.50"))
                .gatewayFee(new BigDecimal("2.00"))
                .netAmount(new BigDecimal("95.50"))
                .currency("BRL")
                .paymentMethod("CREDIT_CARD")
                .gateway("MERCADO_PAGO")
                .gatewayPaymentId("mp-123")
                .status(BillingPaymentStatus.PAID)
                .payerId("payer-123")
                .payerName("Test User")
                .payerEmail("test@example.com")
                .description("Test payment")
                .paidAt(now)
                .createdAt(now)
                .build();

        Invoice invoice = Invoice.builder()
                .id("inv-minimal")
                .payment(payment)
                .invoiceNumber("INV-2024-MIN")
                .pdfUrl(null)
                .hostedUrl(null)
                .createdAt(now)
                .build();

        InvoiceResponseDTO expectedDTO = InvoiceResponseDTO.builder()
                .id("inv-minimal")
                .paymentId(paymentId)
                .invoiceNumber("INV-2024-MIN")
                .pdfUrl(null)
                .hostedUrl(null)
                .createdAt(now)
                .build();

        when(invoiceRepository.findByPaymentId(paymentId)).thenReturn(Optional.of(invoice));
        when(mapper.toDTO(invoice)).thenReturn(expectedDTO);

        InvoiceResponseDTO result = service.execute(paymentId);

        assertThat(result.getPdfUrl()).isNull();
        assertThat(result.getHostedUrl()).isNull();

        verify(invoiceRepository).findByPaymentId(paymentId);
        verify(mapper).toDTO(invoice);
    }
}
