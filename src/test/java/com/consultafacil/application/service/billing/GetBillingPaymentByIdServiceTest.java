package com.consultafacil.application.service.billing;

import com.consultafacil.api.dto.billing.payment.BillingPaymentResponseDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.BillingPayment;
import com.consultafacil.domain.enums.BillingPaymentStatus;
import com.consultafacil.domain.enums.OwnerType;
import com.consultafacil.domain.enums.PaymentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetBillingPaymentByIdServiceTest {

    @Mock
    private BillingPaymentFinder finder;

    @Mock
    private BillingPaymentMapper mapper;

    private GetBillingPaymentByIdService service;

    @BeforeEach
    void setUp() {
        service = new GetBillingPaymentByIdService(finder, mapper);
    }

    @Test
    void execute_returnsMappedBillingPayment() {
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

        BillingPaymentResponseDTO expectedDTO = BillingPaymentResponseDTO.builder()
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

        when(finder.findOrThrow(paymentId)).thenReturn(payment);
        when(mapper.toDTO(payment)).thenReturn(expectedDTO);

        BillingPaymentResponseDTO result = service.execute(paymentId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(paymentId);
        assertThat(result.getPaymentType()).isEqualTo(PaymentType.CONSULTATION);
        assertThat(result.getAmount()).isEqualByComparingTo("150.00");
        assertThat(result.getStatus()).isEqualTo(BillingPaymentStatus.PAID);
        assertThat(result.getPayerName()).isEqualTo("John Doe");

        verify(finder).findOrThrow(paymentId);
        verify(mapper).toDTO(payment);
    }

    @Test
    void execute_throwsResourceNotFoundException_whenPaymentNotFound() {
        String paymentId = "nonexistent-id";

        when(finder.findOrThrow(paymentId))
                .thenThrow(new ResourceNotFoundException("BillingPayment", paymentId));

        assertThatThrownBy(() -> service.execute(paymentId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("BillingPayment")
                .hasMessageContaining(paymentId);

        verify(finder).findOrThrow(paymentId);
    }

    @Test
    void execute_mapsAllFieldsCorrectly() {
        String paymentId = "pay-detailed";
        LocalDateTime createdAt = LocalDateTime.of(2024, 1, 15, 10, 30, 0);
        LocalDateTime paidAt = LocalDateTime.of(2024, 1, 15, 10, 35, 0);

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

        BillingPaymentResponseDTO expectedDTO = BillingPaymentResponseDTO.builder()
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

        when(finder.findOrThrow(paymentId)).thenReturn(payment);
        when(mapper.toDTO(payment)).thenReturn(expectedDTO);

        BillingPaymentResponseDTO result = service.execute(paymentId);

        assertThat(result.getId()).isEqualTo(paymentId);
        assertThat(result.getPaymentType()).isEqualTo(PaymentType.EXAM);
        assertThat(result.getAmount()).isEqualByComparingTo("500.50");
        assertThat(result.getSystemFee()).isEqualByComparingTo("12.51");
        assertThat(result.getGatewayFee()).isEqualByComparingTo("10.01");
        assertThat(result.getNetAmount()).isEqualByComparingTo("477.98");
        assertThat(result.getStatus()).isEqualTo(BillingPaymentStatus.PENDING);
        assertThat(result.getPaidAt()).isNull();
        assertThat(result.getCreatedAt()).isEqualTo(createdAt);
    }
}
