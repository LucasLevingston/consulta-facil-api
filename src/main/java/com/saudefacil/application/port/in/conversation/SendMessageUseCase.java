package com.saudefacil.application.port.in.conversation;

import com.saudefacil.api.dto.messaging.MessageResponseDTO;

public interface SendMessageUseCase {

    MessageResponseDTO execute(String conversationId, String senderId, String content);
}
