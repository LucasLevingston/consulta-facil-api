package com.saudefacil.application.service.conversation;

import com.saudefacil.application.port.in.conversation.MarkConversationAsReadUseCase;
import com.saudefacil.domain.port.out.conversation.MessageRepositoryPort;
import com.saudefacil.domain.port.out.notification.NotificationRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MarkConversationAsReadService implements MarkConversationAsReadUseCase {

    private final MessageRepositoryPort messageRepository;
    private final NotificationRepositoryPort notificationRepository;
    private final ConversationAccessValidator accessValidator;

    @Override
    @Transactional
    public void execute(String conversationId, String userId) {
        accessValidator.findAccessibleConversation(conversationId, userId);
        messageRepository.markAsRead(conversationId, userId);
        notificationRepository.markNewMessagesAsReadByConversation(userId, conversationId);
    }
}
