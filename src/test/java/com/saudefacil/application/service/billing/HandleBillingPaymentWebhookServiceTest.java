package com.saudefacil.application.service.billing;

import com.saudefacil.api.dto.billing.payment.BillingPaymentResponseDTO;
import com.saudefacil.application.port.in.commission.CancelCommissionUseCase;
import com.saudefacil.application.port.in.commission.HandlePaymentPaidCommissionUseCase;
import com.saudefacil.core.exception.MercadoPagoLookupException;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class HandleBillingPaymentWebhookServiceTest {

    @Mock BillingPaymentRepositoryPort paymentRepository;
    @Mock HandlePaymentPaidCommissionUseCase handlePaymentPaidCommissionUseCase;
    @Mock CancelCommissionUseCase cancelCommissionUseCase;

    HandleBillingPaymentWebhookService service;
    BillingPayment pendingPayment;

    @BeforeEach
    void setUp() {
        service = new HandleBillingPaymentWebhookService(paymentRepository,
                handlePaymentPaidCommissionUseCase, new BillingPaymentMapper(), cancelCommissionUseCase);

        pendingPayment = BillingPayment.builder()
                .id("pay-1").gatewayPaymentId("123456").payerId("user-1")
                .amount(new BigDecimal("150.00"))
                .status(BillingPaymentStatus.PENDING).build();

        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(paymentRepository.findByGatewayPaymentId("123456")).thenReturn(Optional.of(pendingPayment));
    }

    private Payment mpPayment(String status, String amount) {
        Payment mp = mock(Payment.class);
        when(mp.getStatus()).thenReturn(status);
        when(mp.getTransactionAmount()).thenReturn(amount == null ? null : new BigDecimal(amount));
        return mp;
    }

    /** Runs the service with PaymentClient returning the given MercadoPago payment; no network is used. */
    private BillingPaymentResponseDTO receiveWebhookFor(Payment mp) {
        try (MockedConstruction<PaymentClient> ignored = mockConstruction(PaymentClient.class,
                (client, ctx) -> when(client.get(anyLong())).thenReturn(mp))) {
            return service.execute("123456");
        }
    }

    @Test
    void approvedAndCoveringAmount_marksPaidAndPaysCommission() {
        BillingPaymentResponseDTO result = receiveWebhookFor(mpPayment("approved", "150.00"));

        assertThat(result.getStatus()).isEqualTo(BillingPaymentStatus.PAID);
        assertThat(pendingPayment.getPaidAt()).isNotNull();
        verify(handlePaymentPaidCommissionUseCase, times(1)).execute(eq("pay-1"), any(), eq("user-1"));
    }

    @Test
    void approvedButUnderpaid_isNotMarkedPaid() {
        BillingPaymentResponseDTO result = receiveWebhookFor(mpPayment("approved", "0.01"));

        assertThat(result.getStatus()).isEqualTo(BillingPaymentStatus.PENDING);
        verifyNoInteractions(handlePaymentPaidCommissionUseCase);
    }

    @Test
    void rejectedStatusFromMercadoPago_marksFailed() {
        assertThat(receiveWebhookFor(mpPayment("rejected", "150.00")).getStatus())
                .isEqualTo(BillingPaymentStatus.FAILED);
    }

    @Test
    void refundedStatusFromMercadoPago_marksRefunded() {
        pendingPayment.setStatus(BillingPaymentStatus.PAID);
        assertThat(receiveWebhookFor(mpPayment("refunded", "150.00")).getStatus())
                .isEqualTo(BillingPaymentStatus.REFUNDED);
    }

    @Test
    void refundedFromMercadoPagoPanel_cancelsReferralCommission() {
        pendingPayment.setStatus(BillingPaymentStatus.PAID);
        receiveWebhookFor(mpPayment("refunded", "150.00"));

        verify(cancelCommissionUseCase).execute("pay-1");
        verifyNoInteractions(handlePaymentPaidCommissionUseCase);
    }

    @Test
    void canceledFromMercadoPago_cancelsReferralCommission() {
        receiveWebhookFor(mpPayment("cancelled", "150.00"));

        assertThat(pendingPayment.getStatus()).isEqualTo(BillingPaymentStatus.CANCELED);
        verify(cancelCommissionUseCase).execute("pay-1");
    }

    @Test
    void approvedPayment_doesNotCancelReferralCommission() {
        receiveWebhookFor(mpPayment("approved", "150.00"));

        verify(cancelCommissionUseCase, never()).execute(any());
    }

    @Test
    void pendingStatusFromMercadoPago_leavesPaymentPending() {
        assertThat(receiveWebhookFor(mpPayment("in_process", "150.00")).getStatus())
                .isEqualTo(BillingPaymentStatus.PENDING);
    }

    @Test
    void repeatedApprovedNotification_paysCommissionOnlyOnce() {
        receiveWebhookFor(mpPayment("approved", "150.00"));
        receiveWebhookFor(mpPayment("approved", "150.00"));

        verify(handlePaymentPaidCommissionUseCase, times(1)).execute(eq("pay-1"), any(), eq("user-1"));
    }

    @Test
    void unknownGatewayPaymentId_throwsResourceNotFound_andNeverCallsMercadoPago() {
        when(paymentRepository.findByGatewayPaymentId("999")).thenReturn(Optional.empty());

        try (MockedConstruction<PaymentClient> mocked = mockConstruction(PaymentClient.class)) {
            assertThatThrownBy(() -> service.execute("999"))
                    .isInstanceOf(ResourceNotFoundException.class);
            assertThat(mocked.constructed()).isEmpty();
        }
    }

    @Test
    void mercadoPagoLookupFailure_throwsLookupException_andKeepsStatus() {
        try (MockedConstruction<PaymentClient> ignored = mockConstruction(PaymentClient.class,
                (client, ctx) -> when(client.get(anyLong())).thenThrow(new RuntimeException("timeout")))) {
            assertThatThrownBy(() -> service.execute("123456"))
                    .isInstanceOf(MercadoPagoLookupException.class);
        }
        assertThat(pendingPayment.getStatus()).isEqualTo(BillingPaymentStatus.PENDING);
        verify(paymentRepository, never()).save(any());
    }
}
