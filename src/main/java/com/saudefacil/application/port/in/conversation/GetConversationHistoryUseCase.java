package com.saudefacil.application.port.in.conversation;

import com.saudefacil.api.dto.messaging.MessageResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface GetConversationHistoryUseCase {

    Page<MessageResponseDTO> execute(String conversationId, String userId, Pageable pageable);
}
