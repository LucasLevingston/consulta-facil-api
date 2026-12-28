package com.consultafacil.core.security;

import com.consultafacil.core.exception.WebhookAuthenticationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Locale;

@Slf4j
@Component
public class MercadoPagoWebhookValidator {

    private static final long MAX_TIMESTAMP_SKEW_SECONDS = 300;
    /** MercadoPago documents ts as milliseconds but its examples use seconds: values above this are milliseconds. */
    private static final long MILLISECONDS_THRESHOLD = 100_000_000_000L;

    @Value("${mercadopago.webhook-secret:}")
    private String webhookSecret;

    /** Only true in local/test profiles. Defaults to false: unsigned webhooks are rejected. */
    @Value("${mercadopago.skip-signature-validation:false}")
    private boolean skipSignatureValidation;

    /**
     * Validates MercadoPago webhook signature.
     * Spec: https://www.mercadopago.com.br/developers/en/docs/your-integrations/notifications/webhooks
     *
     * x-signature header format: ts=TS,v1=HMAC_SHA256_HEX
     * Manifest template: id:[data.id];request-id:[x-request-id];ts:[ts];
     * - dataId is the data.id query parameter; if alphanumeric it is lowercased.
     * - parts absent from the notification are omitted from the manifest.
     *
     * If webhook-secret is blank, the webhook is rejected unless skip-signature-validation is enabled
     * (local/test profiles only).
     */
    public void validate(String dataId, String requestId, String xSignature) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            if (skipSignatureValidation) {
                log.warn("MERCADOPAGO_WEBHOOK_SECRET not configured — skipping signature validation (skip enabled)");
                return;
            }
            log.error("MERCADOPAGO_WEBHOOK_SECRET not configured — rejecting webhook");
            throw new WebhookAuthenticationException("MercadoPago webhook secret not configured");
        }

        if (xSignature == null || xSignature.isBlank()) {
            throw new WebhookAuthenticationException("Missing x-signature header");
        }

        String ts = null;
        String v1 = null;
        for (String part : xSignature.split(",")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length == 2) {
                if ("ts".equals(kv[0])) ts = kv[1];
                if ("v1".equals(kv[0])) v1 = kv[1];
            }
        }

        if (ts == null || v1 == null) {
            throw new WebhookAuthenticationException("Malformed x-signature header");
        }

        long timestamp;
        try {
            timestamp = Long.parseLong(ts);
        } catch (NumberFormatException e) {
            throw new WebhookAuthenticationException("Invalid timestamp in x-signature");
        }

        long now = Instant.now().getEpochSecond();
        long timestampSeconds = timestamp > MILLISECONDS_THRESHOLD ? timestamp / 1000 : timestamp;
        if (Math.abs(now - timestampSeconds) > MAX_TIMESTAMP_SKEW_SECONDS) {
            throw new WebhookAuthenticationException("Webhook timestamp expired — possible replay attack");
        }

        String manifest = buildManifest(dataId, requestId, ts);
        String computed = hmacSha256(webhookSecret, manifest);

        if (!MessageDigest.isEqual(
                computed.getBytes(StandardCharsets.UTF_8),
                v1.getBytes(StandardCharsets.UTF_8))) {
            throw new WebhookAuthenticationException("Invalid MercadoPago webhook signature");
        }
    }

    /** Builds "id:[data.id];request-id:[x-request-id];ts:[ts];", omitting any part that is absent. */
    private String buildManifest(String dataId, String requestId, String ts) {
        StringBuilder manifest = new StringBuilder();
        if (dataId != null && !dataId.isBlank()) {
            String id = dataId.matches("[A-Za-z0-9]+") ? dataId.toLowerCase(Locale.ROOT) : dataId;
            manifest.append("id:").append(id).append(';');
        }
        if (requestId != null && !requestId.isBlank()) {
            manifest.append("request-id:").append(requestId).append(';');
        }
        return manifest.append("ts:").append(ts).append(';').toString();
    }

    private String hmacSha256(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new RuntimeException("Failed to compute HMAC-SHA256", e);
        }
    }
}
