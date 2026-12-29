package com.saudefacil.application.port.in.ai;

import com.saudefacil.api.dto.ai.ChatMessage;

import java.util.List;
import java.util.Map;

public interface AnamnesisExtractionUseCase {
    Map<String, String> execute(List<ChatMessage> messages);
}
