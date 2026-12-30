package com.saudefacil.core.config;

import com.saudefacil.core.exception.ServiceUnavailableException;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "anthropic")
public class AnthropicProperties {
    private String apiKey = "";
    private String model = "claude-haiku-4-5-20251001";

    /** Fails before any call to Anthropic, which would otherwise answer 401 and leave the feature silently empty. */
    public void requireConfigured() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new ServiceUnavailableException(
                    "Assistente de IA indisponível: a chave da Anthropic não está configurada");
        }
    }
}
