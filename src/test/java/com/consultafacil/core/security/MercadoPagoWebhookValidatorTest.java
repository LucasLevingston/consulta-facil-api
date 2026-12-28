package com.consultafacil.core.security;

import com.consultafacil.core.exception.WebhookAuthenticationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MercadoPagoWebhookValidatorTest {

    MercadoPagoWebhookValidator validator;
    static final String SECRET = "test-webhook-secret";

    @BeforeEach
    void setUp() {
        validator = new MercadoPagoWebhookValidator();
        ReflectionTestUtils.setField(validator, "webhookSecret", SECRET);
    }

    /**
     * Manifest built from the documented template, independently of the production code:
     * "id:[data.id];request-id:[x-request-id];ts:[ts];" where every part absent from the
     * notification is removed. Each part is followed by ';', including the last one.
     */
    private static String documentedManifest(String dataIdUrl, String requestIdHeader, String tsHeader) {
        List<String> parts = new ArrayList<>();
        if (dataIdUrl != null) {
            parts.add("id:" + dataIdUrl.toLowerCase(java.util.Locale.ROOT));
        }
        if (requestIdHeader != null) {
            parts.add("request-id:" + requestIdHeader);
        }
        parts.add("ts:" + tsHeader);
        StringBuilder manifest = new StringBuilder();
        for (String part : parts) {
            manifest.append(part).append(';');
        }
        return manifest.toString();
    }

    private static String hmacHex(String manifest) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte b : hash) hex.append(String.format("%02x", b));
        return hex.toString();
    }

    private String signatureFor(String manifest, String ts) throws Exception {
        return "ts=" + ts + ",v1=" + hmacHex(manifest);
    }

    private String buildSignature(String dataId, String requestId) throws Exception {
        String ts = String.valueOf(Instant.now().getEpochSecond());
        return signatureFor(documentedManifest(dataId, requestId, ts), ts);
    }

    @Test
    void validate_validSignature_shouldNotThrow() throws Exception {
        String sig = buildSignature("123456", "req-1");
        assertThatCode(() -> validator.validate("123456", "req-1", sig)).doesNotThrowAnyException();
    }

    @Test
    void validate_manifestEndsWithSemicolon_oldFormatWithoutTrailingSemicolonIsRejected() throws Exception {
        String ts = String.valueOf(Instant.now().getEpochSecond());
        String legacyManifest = "id:123456;request-id:req-1;ts:" + ts; // pre-fix format, no trailing ';'
        String sig = signatureFor(legacyManifest, ts);
        assertThatThrownBy(() -> validator.validate("123456", "req-1", sig))
                .isInstanceOf(WebhookAuthenticationException.class)
                .hasMessageContaining("Invalid MercadoPago");
    }

    @Test
    void validate_alphanumericDataId_isLowercasedInManifest() throws Exception {
        String ts = String.valueOf(Instant.now().getEpochSecond());
        // MercadoPago signs the lowercase form of an alphanumeric data.id
        String sig = signatureFor(documentedManifest("abc123def", "req-1", ts), ts);
        assertThatCode(() -> validator.validate("abc123def", "req-1", sig)).doesNotThrowAnyException();
        // An uppercase id in the query string is normalised the same way
        assertThatCode(() -> validator.validate("ABC123DEF", "req-1", sig)).doesNotThrowAnyException();
    }

    @Test
    void validate_missingRequestId_omitsRequestIdPart() throws Exception {
        String ts = String.valueOf(Instant.now().getEpochSecond());
        String sig = signatureFor(documentedManifest("123456", null, ts), ts);
        assertThatCode(() -> validator.validate("123456", "", sig)).doesNotThrowAnyException();
    }

    @Test
    void validate_missingDataId_omitsIdPart() throws Exception {
        String ts = String.valueOf(Instant.now().getEpochSecond());
        String sig = signatureFor(documentedManifest(null, "req-1", ts), ts);
        assertThatCode(() -> validator.validate(null, "req-1", sig)).doesNotThrowAnyException();
    }

    @Test
    void validate_millisecondTimestamp_isAcceptedWithinSkew() throws Exception {
        String ts = String.valueOf(Instant.now().toEpochMilli());
        String sig = signatureFor(documentedManifest("123456", "req-1", ts), ts);
        assertThatCode(() -> validator.validate("123456", "req-1", sig)).doesNotThrowAnyException();
    }

    @Test
    void validate_tamperedDataId_shouldThrow() throws Exception {
        String sig = buildSignature("123456", "req-1");
        assertThatThrownBy(() -> validator.validate("999999", "req-1", sig))
                .isInstanceOf(WebhookAuthenticationException.class)
                .hasMessageContaining("Invalid MercadoPago");
    }

    @Test
    void validate_blankSecret_shouldRejectByDefault() {
        ReflectionTestUtils.setField(validator, "webhookSecret", "");
        assertThatThrownBy(() -> validator.validate("data-1", "req-1", "ts=123,v1=abc"))
                .isInstanceOf(WebhookAuthenticationException.class)
                .hasMessageContaining("secret not configured");
    }

    @Test
    void validate_nullSecret_shouldRejectByDefault() {
        ReflectionTestUtils.setField(validator, "webhookSecret", null);
        assertThatThrownBy(() -> validator.validate("data-1", "req-1", "ts=123,v1=abc"))
                .isInstanceOf(WebhookAuthenticationException.class);
    }

    @Test
    void validate_blankSecret_withSkipEnabled_shouldSkipAndNotThrow() {
        ReflectionTestUtils.setField(validator, "webhookSecret", "");
        ReflectionTestUtils.setField(validator, "skipSignatureValidation", true);
        assertThatCode(() -> validator.validate("data-1", "req-1", "ts=123,v1=abc")).doesNotThrowAnyException();
    }

    @Test
    void validate_nullSignatureHeader_shouldThrow() {
        assertThatThrownBy(() -> validator.validate("data-1", "req-1", null))
                .isInstanceOf(WebhookAuthenticationException.class)
                .hasMessageContaining("Missing x-signature");
    }

    @Test
    void validate_blankSignatureHeader_shouldThrow() {
        assertThatThrownBy(() -> validator.validate("data-1", "req-1", ""))
                .isInstanceOf(WebhookAuthenticationException.class);
    }

    @Test
    void validate_missingTsField_shouldThrow() {
        assertThatThrownBy(() -> validator.validate("data-1", "req-1", "v1=abc123"))
                .isInstanceOf(WebhookAuthenticationException.class)
                .hasMessageContaining("Malformed");
    }

    @Test
    void validate_missingV1Field_shouldThrow() {
        assertThatThrownBy(() -> validator.validate("data-1", "req-1", "ts=123"))
                .isInstanceOf(WebhookAuthenticationException.class)
                .hasMessageContaining("Malformed");
    }

    @Test
    void validate_invalidTimestamp_shouldThrow() {
        assertThatThrownBy(() -> validator.validate("data-1", "req-1", "ts=not-a-number,v1=abc"))
                .isInstanceOf(WebhookAuthenticationException.class)
                .hasMessageContaining("Invalid timestamp");
    }

    @Test
    void validate_expiredTimestamp_shouldThrow() {
        long old = Instant.now().getEpochSecond() - 600;
        assertThatThrownBy(() -> validator.validate("data-1", "req-1", "ts=" + old + ",v1=abc"))
                .isInstanceOf(WebhookAuthenticationException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void validate_wrongSignature_shouldThrow() {
        long ts = Instant.now().getEpochSecond();
        assertThatThrownBy(() -> validator.validate("data-1", "req-1", "ts=" + ts + ",v1=wrongsignature"))
                .isInstanceOf(WebhookAuthenticationException.class)
                .hasMessageContaining("Invalid MercadoPago");
    }
}
