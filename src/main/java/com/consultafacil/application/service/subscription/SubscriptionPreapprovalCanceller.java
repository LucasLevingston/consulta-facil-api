package com.consultafacil.application.service.subscription;

import com.consultafacil.core.exception.MercadoPagoLookupException;
import com.mercadopago.client.preapproval.PreapprovalClient;
import com.mercadopago.client.preapproval.PreapprovalUpdateRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Stops the recurring charge of a Mercado Pago preapproval. */
@Slf4j
@Component
public class SubscriptionPreapprovalCanceller {

    public void cancel(String preapprovalId) {
        if (preapprovalId == null || preapprovalId.isBlank()) return;
        PreapprovalClient client = new PreapprovalClient();
        try {
            client.update(preapprovalId, PreapprovalUpdateRequest.builder().status("cancelled").build());
            log.info("[Subscription] Preapproval {} cancelled at MercadoPago", preapprovalId);
        } catch (Exception e) {
            if (isAlreadyCancelled(client, preapprovalId)) return;
            log.error("[Subscription] Could not cancel preapproval {}: {}", preapprovalId, e.getMessage());
            throw new MercadoPagoLookupException("Could not cancel preapproval " + preapprovalId, e);
        }
    }

    private boolean isAlreadyCancelled(PreapprovalClient client, String preapprovalId) {
        try {
            String status = client.get(preapprovalId).getStatus();
            return "cancelled".equals(status) || "canceled".equals(status);
        } catch (Exception e) {
            log.warn("[Subscription] Could not read preapproval {}: {}", preapprovalId, e.getMessage());
            return false;
        }
    }
}
