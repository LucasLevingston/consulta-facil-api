package com.saudefacil.application.service.ai;

import com.saudefacil.api.dto.ai.ChatMessage;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnamnesisExtractionServiceTest {

    @Mock AnthropicSyncClient anthropicClient;

    AnamnesisExtractionService service;

    @BeforeEach
    void setUp() {
        service = new AnamnesisExtractionService(
                new AnthropicChatRequestBuilder(new ObjectMapper()), anthropicClient, new ObjectMapper());
    }

    @Test
    void extract_validResponse_returnsParsedMap() throws Exception {
        when(anthropicClient.send(org.mockito.ArgumentMatchers.any()))
                .thenReturn("{\"chiefComplaint\":\"Dor de cabeça\",\"allergies\":\"Nenhuma\"}");

        Map<String, String> result = service.execute(List.of(new ChatMessage("user", "Estou com dor de cabeça")));

        assertThat(result).containsEntry("chiefComplaint", "Dor de cabeça");
        assertThat(result).containsEntry("allergies", "Nenhuma");
    }

    @Test
    void extract_clientThrows_throwsBadGateway() throws Exception {
        when(anthropicClient.send(org.mockito.ArgumentMatchers.any())).thenThrow(new RuntimeException("boom"));

        assertBadGateway(List.of(new ChatMessage("user", "oi")));
    }

    @Test
    void extract_unparseableText_throwsBadGateway() throws Exception {
        when(anthropicClient.send(org.mockito.ArgumentMatchers.any())).thenReturn("não é json");

        assertBadGateway(List.of(new ChatMessage("user", "oi")));
    }

    @Test
    void extract_nullJson_throwsBadGateway() throws Exception {
        when(anthropicClient.send(org.mockito.ArgumentMatchers.any())).thenReturn("null");

        assertBadGateway(List.of(new ChatMessage("user", "oi")));
    }

    private void assertBadGateway(List<ChatMessage> messages) {
        ResponseStatusException error = catchThrowableOfType(() -> service.execute(messages), ResponseStatusException.class);
        assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void extract_aiNotConfigured_propagatesServiceUnavailable() throws Exception {
        when(anthropicClient.send(org.mockito.ArgumentMatchers.any()))
                .thenThrow(new com.saudefacil.core.exception.ServiceUnavailableException("sem chave"));

        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> service.execute(List.of(new ChatMessage("user", "oi"))))
                .isInstanceOf(com.saudefacil.core.exception.ServiceUnavailableException.class);
    }
}
