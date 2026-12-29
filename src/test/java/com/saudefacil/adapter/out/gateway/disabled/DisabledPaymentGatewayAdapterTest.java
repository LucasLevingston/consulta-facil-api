package com.saudefacil.adapter.out.gateway.disabled;

import com.saudefacil.adapter.out.gateway.mock.MockPaymentGatewayAdapter;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.BillingPayment;
import com.saudefacil.domain.port.out.billing.PaymentGatewayPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DisabledPaymentGatewayAdapterTest {

    @ParameterizedTest
    @ValueSource(strings = {"prod", "railway"})
    void productionProfilesNeverGetTheMockGateway(String profile) {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles(profile);
            context.register(MockPaymentGatewayAdapter.class, DisabledPaymentGatewayAdapter.class);
            context.refresh();

            assertThat(context.getBean(PaymentGatewayPort.class)).isInstanceOf(DisabledPaymentGatewayAdapter.class);
        }
    }

    @Test
    void nothingIsMarkedAsPaidCanceledOrRefunded() {
        var gateway = new DisabledPaymentGatewayAdapter();
        var payment = BillingPayment.builder().build();

        assertThatThrownBy(() -> gateway.createPayment(payment)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> gateway.cancelPayment("id")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> gateway.refundPayment("id", BigDecimal.ONE)).isInstanceOf(BadRequestException.class);
    }
}
