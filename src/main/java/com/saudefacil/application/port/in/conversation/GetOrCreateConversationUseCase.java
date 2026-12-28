package com.saudefacil.application.port.in.conversation;

import com.saudefacil.api.dto.messaging.ConversationResponseDTO;

public interface GetOrCreateConversationUseCase {

    ConversationResponseDTO execute(String requesterId, String professionalId);
}
