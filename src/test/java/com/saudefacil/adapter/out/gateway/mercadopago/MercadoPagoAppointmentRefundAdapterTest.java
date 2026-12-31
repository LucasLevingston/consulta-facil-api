package com.saudefacil.adapter.out.gateway.mercadopago;

import com.saudefacil.core.config.MercadoPagoConfig;
import com.saudefacil.core.exception.ServiceUnavailableException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.twice;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@DisplayName("MercadoPagoAppointmentRefundAdapter: refund request (HTTP mocked, no real calls)")
class MercadoPagoAppointmentRefundAdapterTest {

    private static final String REFUNDS_URL = "https://api.mercadopago.com/v1/payments/99999/refunds";
    private static final String KEY = "appointment-refund-99999";
    private static final String TOKEN = "test-access-token";

    private final MercadoPagoConfig config = mock(MercadoPagoConfig.class);
    private final RestTemplate restTemplate = new RestTemplate();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
    private final MercadoPagoAppointmentRefundAdapter adapter =
            new MercadoPagoAppointmentRefundAdapter(config, restTemplate);

    @Test
    @DisplayName("POSTs a full refund to the payment's refunds endpoint with bearer token and idempotency key")
    void refund_postsFullRefundWithAuthAndIdempotencyKey() {
        when(config.getAccessToken()).thenReturn(TOKEN);
        server.expect(once(), requestTo(REFUNDS_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer " + TOKEN))
                .andExpect(header("X-Idempotency-Key", KEY))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        adapter.refund("99999", KEY);

        server.verify();
    }

    @Test
    @DisplayName("A redelivered webhook repeats the same idempotency key, so MercadoPago returns the same refund")
    void refund_retriedWithSameKey_sendsSameKeyEveryTime() {
        when(config.getAccessToken()).thenReturn(TOKEN);
        server.expect(twice(), requestTo(REFUNDS_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Idempotency-Key", KEY))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        adapter.refund("99999", KEY);
        adapter.refund("99999", KEY);

        server.verify();
    }

    @Test
    @DisplayName("A server error from MercadoPago surfaces as an exception for the caller to handle")
    void refund_serverError_throws() {
        when(config.getAccessToken()).thenReturn(TOKEN);
        server.expect(once(), requestTo(REFUNDS_URL)).andRespond(withServerError());

        assertThatThrownBy(() -> adapter.refund("99999", KEY))
                .isInstanceOf(RestClientException.class);
        server.verify();
    }

    @Test
    @DisplayName("A rejected refund (e.g. already refunded) surfaces as an exception")
    void refund_badRequest_throws() {
        when(config.getAccessToken()).thenReturn(TOKEN);
        server.expect(once(), requestTo(REFUNDS_URL)).andRespond(withBadRequest());

        assertThatThrownBy(() -> adapter.refund("99999", KEY))
                .isInstanceOf(RestClientException.class);
        server.verify();
    }

    @Test
    @DisplayName("Without a configured token nothing is sent: the config check fails first")
    void refund_withoutConfiguredToken_neverCallsProvider() {
        doThrow(new ServiceUnavailableException("MercadoPago not configured"))
                .when(config).requireConfigured();

        assertThatThrownBy(() -> adapter.refund("99999", KEY))
                .isInstanceOf(ServiceUnavailableException.class);
    }
}
