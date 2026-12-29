package com.saudefacil.application.service.user;

import com.saudefacil.domain.port.out.conversation.ConversationRepositoryPort;
import com.saudefacil.domain.port.out.conversation.MessageRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

import static com.saudefacil.application.service.user.ExportRowUtils.row;

/** Every message of the conversations the holder takes part in. */
@Component
@RequiredArgsConstructor
public class MessagesExporter {

    private final ConversationRepositoryPort conversations;
    private final MessageRepositoryPort messages;

    public List<Map<String, Object>> export(String userId) {
        return conversations.findByUserId(userId).stream()
                .flatMap(c -> messages.findByConversationId(c.getId(), Pageable.unpaged()).stream())
                .map(m -> row(
                        "conversationId", m.getConversation().getId(),
                        "sentByMe", userId.equals(m.getSender().getId()),
                        "content", m.getContent(), "sentAt", m.getSentAt()))
                .toList();
    }
}
