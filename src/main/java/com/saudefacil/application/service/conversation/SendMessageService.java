package com.saudefacil.application.service.conversation;

import com.saudefacil.api.dto.messaging.MessageResponseDTO;
import com.saudefacil.application.port.in.conversation.SendMessageUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Conversation;
import com.saudefacil.domain.entity.Message;
import com.saudefacil.domain.entity.Notification;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.NotificationStatus;
import com.saudefacil.domain.enums.NotificationType;
import com.saudefacil.domain.port.out.conversation.MessageRepositoryPort;
import com.saudefacil.domain.port.out.notification.NotificationRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@RequiredArgsConstructor
public class SendMessageService implements SendMessageUseCase {

    private final MessageRepositoryPort messageRepository;
    private final UserRepositoryPort userRepository;
    private final NotificationRepositoryPort notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ConversationAccessValidator accessValidator;
    private final MessageMapper mapper;

    @Override
    @Transactional
    public MessageResponseDTO execute(String conversationId, String senderId, String content) {
        Conversation conversation = accessValidator.findAccessibleConversation(conversationId, senderId);

        User sender = findUser(senderId);
        Message message = messageRepository.save(
                Message.builder().conversation(conversation).sender(sender).content(content).build());

        MessageResponseDTO dto = mapper.toDTO(message);
        broadcastAfterCommit("/topic/conversation." + conversationId, dto);

        String recipientId = conversation.getPatient().getId().equals(senderId)
                ? conversation.getProfessional().getId()
                : conversation.getPatient().getId();
        sendNewMessageNotification(conversation, sender, recipientId);

        return dto;
    }

    // Clients that react to the broadcast may read the message back, so it must not go out before the commit.
    private void broadcastAfterCommit(String destination, MessageResponseDTO dto) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            messagingTemplate.convertAndSend(destination, dto);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                messagingTemplate.convertAndSend(destination, dto);
            }
        });
    }

    private User findUser(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private void sendNewMessageNotification(Conversation conversation, User sender, String recipientId) {
        User recipient = findUser(recipientId);
        notificationRepository.save(Notification.builder()
                .type(NotificationType.NEW_MESSAGE)
                .title("Nova mensagem")
                .message(sender.getName() + " te enviou uma mensagem.")
                .targetUser(recipient)
                .conversation(conversation)
                .status(NotificationStatus.PENDING)
                .build());
    }
}
