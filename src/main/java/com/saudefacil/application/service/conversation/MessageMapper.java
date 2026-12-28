package com.saudefacil.application.service.conversation;

import com.saudefacil.api.dto.messaging.MessageResponseDTO;
import com.saudefacil.domain.entity.Message;
import org.springframework.stereotype.Component;

@Component
public class MessageMapper {

    public MessageResponseDTO toDTO(Message m) {
        return new MessageResponseDTO(m.getId(), m.getSender().getId(), m.getSender().getName(),
                m.getContent(), m.getSentAt(), m.getReadAt() != null);
    }
}
