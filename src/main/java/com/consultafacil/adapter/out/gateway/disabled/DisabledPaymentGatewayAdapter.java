package com.consultafacil.adapter.out.gateway.disabled;

import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.domain.entity.BillingPayment;
import com.consultafacil.domain.port.out.billing.PaymentGatewayPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Production has no billing gateway integration. The mock would mark money as paid or refunded without
 * moving any, so there every billing operation is refused instead.
 */
@Component
@Profile("prod | railway")
public class DisabledPaymentGatewayAdapter implements PaymentGatewayPort {

    @Override
    public String gatewayName() {
        return "DISABLED";
    }

    @Override
    public BillingPayment createPayment(BillingPayment payment) {
        throw unavailable();
    }

    @Override
    public BillingPayment cancelPayment(String gatewayPaymentId) {
        throw unavailable();
    }

    @Override
    public BillingPayment refundPayment(String gatewayPaymentId, BigDecimal amount) {
        throw unavailable();
    }

    @Override
    public Map<String, Object> receiveWebhook(Map<String, Object> payload) {
        throw unavailable();
    }

    private BadRequestException unavailable() {
        return new BadRequestException("Billing payments are not available: no payment gateway is configured");
    }
}
