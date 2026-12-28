package com.consultafacil.core.config;

import com.consultafacil.core.exception.ServiceUnavailableException;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
@Getter
public class MercadoPagoConfig {

    /** Default of application.properties when MERCADOPAGO_ACCESS_TOKEN is not set. */
    private static final String PLACEHOLDER_TOKEN = "TEST-your-access-token-here";

    @Value("${mercadopago.access-token}")
    private String accessToken;

    @Value("${mercadopago.success-url}")
    private String successUrl;

    @Value("${mercadopago.failure-url}")
    private String failureUrl;

    @Value("${mercadopago.pending-url}")
    private String pendingUrl;

    /** Public base URL of this API, context path included. Empty keeps the dashboard webhook configuration. */
    @Value("${app.public-api-url:}")
    private String publicApiUrl;

    @Value("${mercadopago.appointment-notification-path:/payments/webhook?source_news=webhooks}")
    private String appointmentNotificationPath;

    public String getAppointmentNotificationUrl() {
        if (publicApiUrl == null || publicApiUrl.isBlank()) {
            return null;
        }
        return publicApiUrl.replaceAll("/+$", "") + appointmentNotificationPath;
    }

    /** Off by default: appointment payments land in the platform account and there is no transfer to the professional. */
    @Value("${mercadopago.appointment-payments-enabled:false}")
    private boolean appointmentPaymentsEnabled;

    public void requireAppointmentPaymentsEnabled() {
        if (!appointmentPaymentsEnabled) {
            throw new ServiceUnavailableException("Pagamento online de consultas indisponível");
        }
    }

    public void requireConfigured() {
        if (accessToken == null || accessToken.isBlank() || PLACEHOLDER_TOKEN.equals(accessToken)) {
            throw new ServiceUnavailableException(
                    "Pagamento online indisponível: o Mercado Pago não está configurado");
        }
    }

    @PostConstruct
    public void init() {
        com.mercadopago.MercadoPagoConfig.setAccessToken(accessToken);
    }
}
