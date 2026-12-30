package com.saudefacil.application.service.conversation;

import com.saudefacil.domain.entity.Conversation;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.conversation.ConversationRepositoryPort;
import com.saudefacil.domain.port.out.conversation.MessageRepositoryPort;
import com.saudefacil.domain.port.out.notification.NotificationRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MarkConversationAsReadServiceTest {

    @Mock ConversationRepositoryPort conversationRepository;
    @Mock MessageRepositoryPort messageRepository;
    @Mock NotificationRepositoryPort notificationRepository;

    MarkConversationAsReadService service;

    private User patient() {
        return User.builder().id("patient-1").name("Paciente").role(UserRole.PATIENT).build();
    }

    private User professional() {
        return User.builder().id("prof-1").name("Dr. João").role(UserRole.PROFESSIONAL).build();
    }

    private Conversation conversation(User patient, User professional) {
        return Conversation.builder().id("conv-1").patient(patient).professional(professional)
                .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now()).build();
    }

    @BeforeEach
    void setUp() {
        service = new MarkConversationAsReadService(messageRepository, notificationRepository,
                new ConversationAccessValidator(conversationRepository));
    }

    @Test
    void markAsRead_updatesReadAt() {
        when(conversationRepository.findById("conv-1")).thenReturn(Optional.of(conversation(patient(), professional())));

        service.execute("conv-1", "patient-1");

        verify(messageRepository).markAsRead("conv-1", "patient-1");
    }

    @Test
    void markAsRead_alsoMarksThatUsersNewMessageNotificationsForTheConversation() {
        when(conversationRepository.findById("conv-1")).thenReturn(Optional.of(conversation(patient(), professional())));

        service.execute("conv-1", "patient-1");

        verify(notificationRepository).markNewMessagesAsReadByConversation("patient-1", "conv-1");
    }

    @Test
    void markAsRead_nonParticipant_changesNothing() {
        when(conversationRepository.findById("conv-1")).thenReturn(Optional.of(conversation(patient(), professional())));

        assertThatThrownBy(() -> service.execute("conv-1", "intruder"))
                .isInstanceOf(ResponseStatusException.class);

        verify(messageRepository, never()).markAsRead("conv-1", "intruder");
        verify(notificationRepository, never()).markNewMessagesAsReadByConversation("conv-1", "intruder");
    }
}
