package com.consultafacil.application.service.billing;

import com.consultafacil.application.port.in.commission.HandlePaymentPaidCommissionUseCase;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.BillingPayment;
import com.consultafacil.domain.enums.BillingPaymentStatus;
import com.consultafacil.domain.port.out.billing.BillingPaymentRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WebhookIdempotencyTest {

    @Mock BillingPaymentRepositoryPort paymentRepository;
    @Mock HandlePaymentPaidCommissionUseCase handlePaymentPaidCommissionUseCase;

    HandleBillingPaymentWebhookService service;

    @BeforeEach
    void setUp() {
        service = new HandleBillingPaymentWebhookService(paymentRepository,
                handlePaymentPaidCommissionUseCase, new BillingPaymentMapper());
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void sameGatewayPaymentId_sentTwice_commissionFiresOnlyOnce() {
        BillingPayment pendingPayment = BillingPayment.builder()
                .id("pay-idem-1")
                .gatewayPaymentId("GW-123")
                .payerId("user-1")
                .amount(BigDecimal.TEN)
                .status(BillingPaymentStatus.PENDING)
                .build();

        // First call: payment is PENDING → transitions to PAID → commission fires
        when(paymentRepository.findByGatewayPaymentId("GW-123")).thenReturn(Optional.of(pendingPayment));
        service.execute("GW-123", "PAID");

        // Now payment is already PAID; second call should not trigger commission again
        // wasPending is false because status == PAID now
        service.execute("GW-123", "PAID");

        verify(handlePaymentPaidCommissionUseCase, times(1))
                .execute(eq("pay-idem-1"), any(), eq("user-1"));
    }

    @Test
    void nullGatewayPaymentId_throws_resourceNotFound() {
        when(paymentRepository.findByGatewayPaymentId(null)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(null, "PAID"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void wasPending_calculatedBeforeSetStatus_commissionFires() {
        BillingPayment pendingPayment = BillingPayment.builder()
                .id("pay-idem-2")
                .gatewayPaymentId("GW-456")
                .payerId("user-2")
                .amount(new BigDecimal("150.00"))
                .status(BillingPaymentStatus.PENDING)
                .build();

        when(paymentRepository.findByGatewayPaymentId("GW-456")).thenReturn(Optional.of(pendingPayment));

        service.execute("GW-456", "PAID");

        // Commission must fire: payment was PENDING before setStatus mutated it to PAID
        verify(handlePaymentPaidCommissionUseCase, times(1))
                .execute(eq("pay-idem-2"), any(), eq("user-2"));
    }
}
