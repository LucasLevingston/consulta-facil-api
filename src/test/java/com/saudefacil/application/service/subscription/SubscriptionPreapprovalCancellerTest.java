package com.saudefacil.application.service.subscription;

import com.saudefacil.core.exception.MercadoPagoLookupException;
import com.mercadopago.client.preapproval.PreapprovalClient;
import com.mercadopago.client.preapproval.PreapprovalUpdateRequest;
import com.mercadopago.resources.preapproval.Preapproval;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SubscriptionPreapprovalCancellerTest {

    private final SubscriptionPreapprovalCanceller canceller = new SubscriptionPreapprovalCanceller();

    @Test
    void blankId_doesNotCallMercadoPago() {
        try (MockedConstruction<PreapprovalClient> mp = mockConstruction(PreapprovalClient.class)) {
            canceller.cancel(null);
            canceller.cancel(" ");
            assertThat(mp.constructed()).isEmpty();
        }
    }

    @Test
    void cancel_updatesPreapproval() throws Exception {
        try (MockedConstruction<PreapprovalClient> mp = mockConstruction(PreapprovalClient.class)) {
            canceller.cancel("pa-1");
            verify(mp.constructed().get(0)).update(eq("pa-1"), any());
        }
    }

    @Test
    void cancel_sendsDocumentedCanceledStatus() throws Exception {
        try (MockedConstruction<PreapprovalClient> mp = mockConstruction(PreapprovalClient.class)) {
            canceller.cancel("pa-1");
            ArgumentCaptor<PreapprovalUpdateRequest> captor = ArgumentCaptor.forClass(PreapprovalUpdateRequest.class);
            verify(mp.constructed().get(0)).update(eq("pa-1"), captor.capture());
            assertThat(captor.getValue().getStatus()).isEqualTo("canceled");
        }
    }

    @Test
    void failedUpdate_isIgnoredOnlyWhenAlreadyCancelled() {
        Preapproval cancelled = mock(Preapproval.class);
        when(cancelled.getStatus()).thenReturn("cancelled");

        try (var mp = mockConstruction(PreapprovalClient.class, (client, ctx) -> {
            when(client.update(eq("pa-1"), any())).thenThrow(new RuntimeException("400"));
            when(client.get("pa-1")).thenReturn(cancelled);
        })) {
            assertThatCode(() -> canceller.cancel("pa-1")).doesNotThrowAnyException();
        }

        try (var mp = mockConstruction(PreapprovalClient.class, (client, ctx) -> {
            when(client.update(eq("pa-1"), any())).thenThrow(new RuntimeException("500"));
            when(client.get("pa-1")).thenThrow(new RuntimeException("500"));
        })) {
            assertThatThrownBy(() -> canceller.cancel("pa-1")).isInstanceOf(MercadoPagoLookupException.class);
        }
    }
}
