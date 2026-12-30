package com.saudefacil.adapter.out.gateway.mercadopago;

import com.saudefacil.core.config.MercadoPagoConfig;
import com.saudefacil.domain.port.out.appointment.AppointmentPaymentRefundPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class MercadoPagoAppointmentRefundAdapter implements AppointmentPaymentRefundPort {

    static final String REFUNDS_URL = "https://api.mercadopago.com/v1/payments/%s/refunds";
    static final String IDEMPOTENCY_HEADER = "X-Idempotency-Key";

    private static final int TIMEOUT_MS = 10_000;

    private final MercadoPagoConfig config;
    private final RestTemplate restTemplate;

    @Autowired
    public MercadoPagoAppointmentRefundAdapter(MercadoPagoConfig config) {
        this(config, createRestTemplate());
    }

    MercadoPagoAppointmentRefundAdapter(MercadoPagoConfig config, RestTemplate restTemplate) {
        this.config = config;
        this.restTemplate = restTemplate;
    }

    // Without timeouts a stalled MercadoPago call would hold the webhook thread indefinitely.
    private static RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(TIMEOUT_MS);
        factory.setReadTimeout(TIMEOUT_MS);
        return new RestTemplate(factory);
    }

    @Override
    public void refund(String paymentId, String idempotencyKey) {
        // Throws when the access token is missing or still the placeholder: no call leaves the server then.
        config.requireConfigured();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(config.getAccessToken());
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set(IDEMPOTENCY_HEADER, idempotencyKey);

        // No body: MercadoPago refunds the full amount of the payment.
        restTemplate.exchange(String.format(REFUNDS_URL, paymentId), HttpMethod.POST,
                new HttpEntity<>(headers), Void.class);
    }
}
