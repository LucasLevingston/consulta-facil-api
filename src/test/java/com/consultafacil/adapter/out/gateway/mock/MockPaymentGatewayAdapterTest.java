package com.consultafacil.adapter.out.gateway.mock;

import com.consultafacil.domain.entity.BillingPayment;
import com.consultafacil.domain.enums.BillingPaymentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MockPaymentGatewayAdapterTest {

    MockPaymentGatewayAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new MockPaymentGatewayAdapter();
    }

    @Test
    void gatewayName_returnsMock() {
        assertThat(adapter.gatewayName()).isEqualTo("MOCK");
    }

    @Test
    void createPayment_setsGatewayPaymentIdWithMockPrefix() {
        BillingPayment payment = BillingPayment.builder()
                .amount(new BigDecimal("150.00"))
                .build();

        BillingPayment result = adapter.createPayment(payment);

        assertThat(result.getGatewayPaymentId()).startsWith("MOCK-");
    }

    @Test
    void createPayment_setsStatusToPaid() {
        BillingPayment payment = BillingPayment.builder()
                .amount(new BigDecimal("100.00"))
                .build();

        BillingPayment result = adapter.createPayment(payment);

        assertThat(result.getStatus()).isEqualTo(BillingPaymentStatus.PAID);
    }

    @Test
    void createPayment_setsPaidAtToNonNull() {
        BillingPayment payment = BillingPayment.builder()
                .amount(new BigDecimal("200.00"))
                .build();

        BillingPayment result = adapter.createPayment(payment);

        assertThat(result.getPaidAt()).isNotNull();
    }

    @Test
    void createPayment_returnsSamePaymentInstance() {
        BillingPayment payment = BillingPayment.builder()
                .amount(new BigDecimal("50.00"))
                .build();

        BillingPayment result = adapter.createPayment(payment);

        assertThat(result).isSameAs(payment);
    }

    @Test
    void cancelPayment_returnsPaymentWithCanceledStatus() {
        BillingPayment result = adapter.cancelPayment("MOCK-ABC123");

        assertThat(result.getStatus()).isEqualTo(BillingPaymentStatus.CANCELED);
    }

    @Test
    void cancelPayment_preservesGatewayPaymentId() {
        BillingPayment result = adapter.cancelPayment("MOCK-XYZ789");

        assertThat(result.getGatewayPaymentId()).isEqualTo("MOCK-XYZ789");
    }

    @Test
    void refundPayment_returnsPaymentWithRefundedStatus() {
        BillingPayment result = adapter.refundPayment("MOCK-REF001", new BigDecimal("75.00"));

        assertThat(result.getStatus()).isEqualTo(BillingPaymentStatus.REFUNDED);
    }

    @Test
    void refundPayment_preservesGatewayPaymentId() {
        BillingPayment result = adapter.refundPayment("MOCK-REF002", new BigDecimal("30.00"));

        assertThat(result.getGatewayPaymentId()).isEqualTo("MOCK-REF002");
    }

    @Test
    void receiveWebhook_returnsOkStatus() {
        Map<String, Object> payload = Map.of("type", "payment.created", "id", "123");

        Map<String, Object> result = adapter.receiveWebhook(payload);

        assertThat(result).containsEntry("status", "ok");
        assertThat(result).containsEntry("gateway", "MOCK");
    }

    @Test
    void receiveWebhook_emptyPayload_returnsOkStatus() {
        Map<String, Object> result = adapter.receiveWebhook(Map.of());

        assertThat(result).containsEntry("status", "ok");
    }
}
