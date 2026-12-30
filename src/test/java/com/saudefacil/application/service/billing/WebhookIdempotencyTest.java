package com.saudefacil.application.service.billing;

import com.saudefacil.application.port.in.commission.CancelCommissionUseCase;
import com.saudefacil.application.port.in.commission.HandlePaymentPaidCommissionUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.BillingPayment;
import com.saudefacil.domain.enums.BillingPaymentStatus;
import com.saudefacil.domain.port.out.billing.BillingPaymentRepositoryPort;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.resources.payment.Payment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WebhookIdempotencyTest {

    @Mock BillingPaymentRepositoryPort paymentRepository;
    @Mock HandlePaymentPaidCommissionUseCase handlePaymentPaidCommissionUseCase;
    @Mock CancelCommissionUseCase cancelCommissionUseCase;

    HandleBillingPaymentWebhookService service;

    @BeforeEach
    void setUp() {
        service = new HandleBillingPaymentWebhookService(paymentRepository,
                handlePaymentPaidCommissionUseCase, new BillingPaymentMapper(), cancelCommissionUseCase);
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private Payment approved(String amount) {
        Payment mp = mock(Payment.class);
        when(mp.getStatus()).thenReturn("approved");
        when(mp.getTransactionAmount()).thenReturn(new BigDecimal(amount));
        return mp;
    }

    @Test
    void sameGatewayPaymentId_sentTwice_commissionFiresOnlyOnce() {
        BillingPayment pendingPayment = BillingPayment.builder()
                .id("pay-idem-1")
                .gatewayPaymentId("123456")
                .payerId("user-1")
                .amount(BigDecimal.TEN)
                .status(BillingPaymentStatus.PENDING)
                .build();

        // First call: payment is PENDING → transitions to PAID → commission fires
        when(paymentRepository.findByGatewayPaymentId("123456")).thenReturn(Optional.of(pendingPayment));
        Payment mp = approved("10.00");
        try (MockedConstruction<PaymentClient> mocked = mockConstruction(PaymentClient.class,
                (client, ctx) -> when(client.get(anyLong())).thenReturn(mp))) {
            service.execute("123456");

            // Now payment is already PAID; second call should not trigger commission again
            // wasPending is false because status == PAID now
            service.execute("123456");
        }

        verify(handlePaymentPaidCommissionUseCase, times(1))
                .execute(eq("pay-idem-1"), any(), eq("user-1"));
    }

    @Test
    void nullGatewayPaymentId_throws_resourceNotFound() {
        when(paymentRepository.findByGatewayPaymentId(null)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void wasPending_calculatedBeforeSetStatus_commissionFires() {
        BillingPayment pendingPayment = BillingPayment.builder()
                .id("pay-idem-2")
                .gatewayPaymentId("456789")
                .payerId("user-2")
                .amount(new BigDecimal("150.00"))
                .status(BillingPaymentStatus.PENDING)
                .build();

        when(paymentRepository.findByGatewayPaymentId("456789")).thenReturn(Optional.of(pendingPayment));

        Payment mp = approved("150.00");
        try (MockedConstruction<PaymentClient> ignored = mockConstruction(PaymentClient.class,
                (client, ctx) -> when(client.get(anyLong())).thenReturn(mp))) {
            service.execute("456789");
        }

        // Commission must fire: payment was PENDING before setStatus mutated it to PAID
        verify(handlePaymentPaidCommissionUseCase, times(1))
                .execute(eq("pay-idem-2"), any(), eq("user-2"));
    }
}
