package com.consultafacil.application.service.billing;

import com.consultafacil.api.dto.billing.invoice.InvoiceResponseDTO;
import com.consultafacil.domain.entity.BillingPayment;
import com.consultafacil.domain.entity.Invoice;
import com.consultafacil.domain.enums.BillingPaymentStatus;
import com.consultafacil.domain.enums.PaymentType;
import com.consultafacil.domain.port.out.billing.InvoiceRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListInvoicesServiceTest {

    @Mock
    private InvoiceRepositoryPort invoiceRepository;

    @Mock
    private InvoiceMapper mapper;

    private ListInvoicesService service;

    @BeforeEach
    void setUp() {
        service = new ListInvoicesService(invoiceRepository, mapper);
    }

    @Test
    void execute_returnsListOfMappedInvoices() {
        LocalDateTime now = LocalDateTime.now();

        BillingPayment payment1 = BillingPayment.builder()
                .id("pay-1")
                .paymentType(PaymentType.CONSULTATION)
                .amount(new BigDecimal("100.00"))
                .status(BillingPaymentStatus.PAID)
                .createdAt(now)
                .build();

        BillingPayment payment2 = BillingPayment.builder()
                .id("pay-2")
                .paymentType(PaymentType.PROCEDURE)
                .amount(new BigDecimal("200.00"))
                .status(BillingPaymentStatus.PAID)
                .createdAt(now)
                .build();

        Invoice invoice1 = Invoice.builder()
                .id("inv-1")
                .payment(payment1)
                .invoiceNumber("INV-2024-001")
                .pdfUrl("https://example.com/inv-1.pdf")
                .hostedUrl("https://example.com/view/inv-1")
                .createdAt(now)
                .build();

        Invoice invoice2 = Invoice.builder()
                .id("inv-2")
                .payment(payment2)
                .invoiceNumber("INV-2024-002")
                .pdfUrl("https://example.com/inv-2.pdf")
                .hostedUrl("https://example.com/view/inv-2")
                .createdAt(now)
                .build();

        InvoiceResponseDTO dto1 = InvoiceResponseDTO.builder()
                .id("inv-1")
                .paymentId("pay-1")
                .invoiceNumber("INV-2024-001")
                .pdfUrl("https://example.com/inv-1.pdf")
                .hostedUrl("https://example.com/view/inv-1")
                .createdAt(now)
                .build();

        InvoiceResponseDTO dto2 = InvoiceResponseDTO.builder()
                .id("inv-2")
                .paymentId("pay-2")
                .invoiceNumber("INV-2024-002")
                .pdfUrl("https://example.com/inv-2.pdf")
                .hostedUrl("https://example.com/view/inv-2")
                .createdAt(now)
                .build();

        when(invoiceRepository.findAll()).thenReturn(List.of(invoice1, invoice2));
        when(mapper.toDTO(invoice1)).thenReturn(dto1);
        when(mapper.toDTO(invoice2)).thenReturn(dto2);

        List<InvoiceResponseDTO> results = service.execute();

        assertThat(results).hasSize(2);
        assertThat(results.get(0).getId()).isEqualTo("inv-1");
        assertThat(results.get(0).getInvoiceNumber()).isEqualTo("INV-2024-001");
        assertThat(results.get(1).getId()).isEqualTo("inv-2");
        assertThat(results.get(1).getInvoiceNumber()).isEqualTo("INV-2024-002");

        verify(invoiceRepository).findAll();
    }

    @Test
    void execute_returnsEmptyList_whenNoInvoices() {
        when(invoiceRepository.findAll()).thenReturn(Collections.emptyList());

        List<InvoiceResponseDTO> results = service.execute();

        assertThat(results).isEmpty();

        verify(invoiceRepository).findAll();
    }

    @Test
    void execute_mapsAllFieldsCorrectly() {
        LocalDateTime createdAt1 = LocalDateTime.of(2024, 1, 10, 9, 15, 0);
        LocalDateTime createdAt2 = LocalDateTime.of(2024, 2, 15, 14, 30, 0);

        BillingPayment payment1 = BillingPayment.builder()
                .id("pay-100")
                .paymentType(PaymentType.CONSULTATION)
                .amount(new BigDecimal("150.50"))
                .status(BillingPaymentStatus.PAID)
                .createdAt(createdAt1)
                .build();

        BillingPayment payment2 = BillingPayment.builder()
                .id("pay-200")
                .paymentType(PaymentType.EXAM)
                .amount(new BigDecimal("350.75"))
                .status(BillingPaymentStatus.PAID)
                .createdAt(createdAt2)
                .build();

        Invoice invoice1 = Invoice.builder()
                .id("inv-detailed-1")
                .payment(payment1)
                .invoiceNumber("INV-2024-00001")
                .pdfUrl("https://cdn.example.com/docs/inv-100.pdf")
                .hostedUrl("https://portal.example.com/inv/100")
                .createdAt(createdAt1)
                .build();

        Invoice invoice2 = Invoice.builder()
                .id("inv-detailed-2")
                .payment(payment2)
                .invoiceNumber("INV-2024-00002")
                .pdfUrl("https://cdn.example.com/docs/inv-200.pdf")
                .hostedUrl("https://portal.example.com/inv/200")
                .createdAt(createdAt2)
                .build();

        InvoiceResponseDTO dto1 = InvoiceResponseDTO.builder()
                .id("inv-detailed-1")
                .paymentId("pay-100")
                .invoiceNumber("INV-2024-00001")
                .pdfUrl("https://cdn.example.com/docs/inv-100.pdf")
                .hostedUrl("https://portal.example.com/inv/100")
                .createdAt(createdAt1)
                .build();

        InvoiceResponseDTO dto2 = InvoiceResponseDTO.builder()
                .id("inv-detailed-2")
                .paymentId("pay-200")
                .invoiceNumber("INV-2024-00002")
                .pdfUrl("https://cdn.example.com/docs/inv-200.pdf")
                .hostedUrl("https://portal.example.com/inv/200")
                .createdAt(createdAt2)
                .build();

        when(invoiceRepository.findAll()).thenReturn(List.of(invoice1, invoice2));
        when(mapper.toDTO(invoice1)).thenReturn(dto1);
        when(mapper.toDTO(invoice2)).thenReturn(dto2);

        List<InvoiceResponseDTO> results = service.execute();

        assertThat(results).hasSize(2);

        InvoiceResponseDTO result1 = results.get(0);
        assertThat(result1.getId()).isEqualTo("inv-detailed-1");
        assertThat(result1.getPaymentId()).isEqualTo("pay-100");
        assertThat(result1.getInvoiceNumber()).isEqualTo("INV-2024-00001");
        assertThat(result1.getPdfUrl()).isEqualTo("https://cdn.example.com/docs/inv-100.pdf");
        assertThat(result1.getHostedUrl()).isEqualTo("https://portal.example.com/inv/100");
        assertThat(result1.getCreatedAt()).isEqualTo(createdAt1);

        InvoiceResponseDTO result2 = results.get(1);
        assertThat(result2.getId()).isEqualTo("inv-detailed-2");
        assertThat(result2.getPaymentId()).isEqualTo("pay-200");
        assertThat(result2.getInvoiceNumber()).isEqualTo("INV-2024-00002");
        assertThat(result2.getPdfUrl()).isEqualTo("https://cdn.example.com/docs/inv-200.pdf");
        assertThat(result2.getHostedUrl()).isEqualTo("https://portal.example.com/inv/200");
        assertThat(result2.getCreatedAt()).isEqualTo(createdAt2);
    }

    @Test
    void execute_returnsSingleInvoice() {
        LocalDateTime now = LocalDateTime.now();

        BillingPayment payment = BillingPayment.builder()
                .id("pay-single")
                .paymentType(PaymentType.SUBSCRIPTION)
                .amount(new BigDecimal("100.00"))
                .status(BillingPaymentStatus.PAID)
                .createdAt(now)
                .build();

        Invoice invoice = Invoice.builder()
                .id("inv-single")
                .payment(payment)
                .invoiceNumber("INV-2024-999")
                .pdfUrl("https://example.com/inv-single.pdf")
                .hostedUrl("https://example.com/view/inv-single")
                .createdAt(now)
                .build();

        InvoiceResponseDTO dto = InvoiceResponseDTO.builder()
                .id("inv-single")
                .paymentId("pay-single")
                .invoiceNumber("INV-2024-999")
                .pdfUrl("https://example.com/inv-single.pdf")
                .hostedUrl("https://example.com/view/inv-single")
                .createdAt(now)
                .build();

        when(invoiceRepository.findAll()).thenReturn(List.of(invoice));
        when(mapper.toDTO(invoice)).thenReturn(dto);

        List<InvoiceResponseDTO> results = service.execute();

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getId()).isEqualTo("inv-single");

        verify(invoiceRepository).findAll();
    }
}
