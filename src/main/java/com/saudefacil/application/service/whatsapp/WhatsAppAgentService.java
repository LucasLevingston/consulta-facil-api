package com.saudefacil.application.service.whatsapp;
import com.saudefacil.domain.entity.User;
import java.time.Clock;
import com.saudefacil.application.service.ai.AnthropicMessagesClient;

import com.saudefacil.application.port.in.whatsapp.WhatsAppWebhookUseCase;
import com.saudefacil.core.config.AnthropicProperties;
import com.saudefacil.domain.entity.WhatsAppConversation;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import com.saudefacil.domain.port.out.whatsapp.WhatsAppConversationRepositoryPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class WhatsAppAgentService implements WhatsAppWebhookUseCase {

    private final AnthropicProperties anthropicProperties;
    private final WhatsAppConversationRepositoryPort conversationRepository;
    private final UserRepositoryPort userRepository;
    private final AnthropicMessagesClient anthropicClient;
    private final WhatsAppToolSchemaBuilder toolSchemaBuilder;
    private final WhatsAppToolExecutor toolExecutor;
    private final WhatsAppHistoryDeserializer historyDeserializer;
    private final WhatsAppHistoryTrimmer historyTrimmer;
    private final WhatsAppHistorySerializer historySerializer;
    private final WhatsAppSystemPromptBuilder systemPromptBuilder;
    private final WhatsAppResponseTextExtractor responseTextExtractor;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional
    public String processMessage(String fromWhatsApp, String messageBody) {
        String phone = fromWhatsApp.replace("whatsapp:", "").trim();
        if (anthropicProperties.getApiKey() == null || anthropicProperties.getApiKey().isBlank()) {
            log.warn("[WhatsAppAgent] ANTHROPIC_API_KEY não configurada");
            return "Desculpe, o assistente de IA está temporariamente indisponível.";
        }

        // A number shared by several accounts does not identify anyone.
        List<User> owners = userRepository.findByPhoneIn(PhoneNumberUtils.storedForms(phone));
        List<User> active = owners.stream().filter(u -> u.getDeletedAt() == null).toList();
        // A number known only from closed accounts may have a new holder: its history is kept, unread.
        if (active.isEmpty() && !owners.isEmpty()) {
            return "Não há uma conta ativa para este número.";
        }
        String userId = active.size() == 1 ? active.get(0).getId() : null;
        WhatsAppConversation conversation = conversationRepository.findByPhoneNumber(phone)
                .orElseGet(() -> WhatsAppConversation.builder().phoneNumber(phone).build());

        List<Map<String, Object>> history = historyDeserializer.deserialize(conversation.getHistoryJson());
        history.add(Map.of("role", "user", "content", messageBody));

        try {
            String reply = callClaude(userId, history);
            history.add(Map.of("role", "assistant", "content", reply));
            history = historyTrimmer.trim(history);
            conversation.setHistoryJson(historySerializer.serialize(history));
            conversationRepository.save(conversation);
            return reply;
        } catch (Exception e) {
            log.error("[WhatsAppAgent] Erro ao processar mensagem: {}", e.getMessage());
            return "Desculpe, ocorreu um erro. Tente novamente em instantes.";
        }
    }

    private String callClaude(String userId, List<Map<String, Object>> history) throws Exception {
        String today = LocalDateTime.now(clock).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        JsonNode response = anthropicClient.send(
                systemPromptBuilder.buildSystemPrompt(userId, today), history, toolSchemaBuilder.build());
        if ("tool_use".equals(response.path("stop_reason").asText())) {
            return handleToolUse(userId, response, history, today);
        }
        return responseTextExtractor.extractText(response);
    }

    private String handleToolUse(String userId, JsonNode response,
                                  List<Map<String, Object>> history, String today) throws Exception {
        JsonNode assistantContent = response.path("content");
        List<Map<String, Object>> updatedHistory = new ArrayList<>(history);
        updatedHistory.add(Map.of("role", "assistant", "content",
                objectMapper.convertValue(assistantContent, Object.class)));

        List<Map<String, Object>> toolResults = new ArrayList<>();
        for (JsonNode block : assistantContent) {
            if ("tool_use".equals(block.path("type").asText())) {
                String result = toolExecutor.execute(userId, block.path("name").asText(), block.path("input"));
                toolResults.add(Map.of(
                        "type", "tool_result",
                        "tool_use_id", block.path("id").asText(),
                        "content", result));
            }
        }
        updatedHistory.add(Map.of("role", "user", "content", toolResults));

        JsonNode followUp = anthropicClient.send(systemPromptBuilder.buildSystemPrompt(userId, today), updatedHistory, null);
        return responseTextExtractor.extractText(followUp);
    }
}
