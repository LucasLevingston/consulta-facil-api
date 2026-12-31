package com.saudefacil.application.service.ai;

import com.saudefacil.api.dto.ai.ChatMessage;
import com.saudefacil.application.port.in.ai.AnamnesisExtractionUseCase;
import com.saudefacil.core.exception.ServiceUnavailableException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.saudefacil.application.service.ai.AiConstants.MODEL_HAIKU;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnamnesisExtractionService implements AnamnesisExtractionUseCase {

    private static final String SYSTEM_PROMPT = """
            Você receberá uma conversa entre assistente e paciente sobre anamnese de saúde.
            Extraia as informações e retorne APENAS um JSON válido com estes campos (strings, vazio se não mencionado):
            {"chiefComplaint":"","currentMedications":"","allergies":"","medicalHistory":"","familyHistory":"","observations":""}
            Responda APENAS o JSON, sem markdown, sem explicação.
            """;

    private final AnthropicChatRequestBuilder requestBuilder;
    private final AnthropicSyncClient anthropicClient;
    private final ObjectMapper objectMapper;

    @Override
    public Map<String, String> execute(List<ChatMessage> messages) {
        try {
            String conversation = messages.stream()
                    .map(m -> (m.role().equals("user") ? "Paciente" : "Assistente") + ": " + m.content())
                    .collect(Collectors.joining("\n"));

            List<ChatMessage> payload = List.of(new ChatMessage("user", conversation));
            String requestBody = requestBuilder.build(MODEL_HAIKU, SYSTEM_PROMPT, payload, 512, false);
            String text = anthropicClient.send(requestBody);

            Map<String, String> extracted = objectMapper.readValue(text, new TypeReference<Map<String, String>>() {});
            return Objects.requireNonNull(extracted, "resposta sem campos");
        } catch (ServiceUnavailableException e) {
            throw e;
        } catch (Exception e) {
            log.error("[AnamnesisExtractionService] Error extracting anamnesis: {}", e.getMessage(), e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Falha ao extrair anamnese");
        }
    }
}
