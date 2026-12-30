package com.saudefacil.application.service.ai;

import com.saudefacil.core.config.AnthropicProperties;
import com.saudefacil.core.exception.ServiceUnavailableException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AnthropicSyncClientTest {

    @Test
    void send_withoutApiKey_failsBeforeCallingAnthropic() {
        AnthropicProperties semChave = new AnthropicProperties();
        AnthropicSyncClient client = new AnthropicSyncClient(semChave, new ObjectMapper());

        assertThatThrownBy(() -> client.send("{}"))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessageContaining("chave da Anthropic não está configurada");
    }

    @Test
    void send_withBlankApiKey_failsBeforeCallingAnthropic() {
        AnthropicProperties espacos = new AnthropicProperties();
        espacos.setApiKey("   ");
        AnthropicSyncClient client = new AnthropicSyncClient(espacos, new ObjectMapper());

        assertThatThrownBy(() -> client.send("{}"))
                .isInstanceOf(ServiceUnavailableException.class);
    }
}
