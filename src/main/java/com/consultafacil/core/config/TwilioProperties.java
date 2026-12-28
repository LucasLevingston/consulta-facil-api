package com.consultafacil.core.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "twilio")
public class TwilioProperties {
    private String accountSid = "";
    private String authToken = "";
    private String whatsappFrom = "whatsapp:+14155238886";
    /** Only true in local/test profiles. Defaults to false: unsigned webhooks are rejected. */
    private boolean skipSignatureValidation = false;
}
