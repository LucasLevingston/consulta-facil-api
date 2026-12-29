package com.saudefacil.application.port.in.conversation;

import com.saudefacil.api.dto.messaging.ConversationResponseDTO;

import java.util.List;

public interface ListConversationsUseCase {

    List<ConversationResponseDTO> execute(String userId);
}
