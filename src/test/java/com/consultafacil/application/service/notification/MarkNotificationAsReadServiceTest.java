package com.consultafacil.application.service.notification;

import com.consultafacil.api.dto.notification.NotificationResponseDTO;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Notification;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.NotificationStatus;
import com.consultafacil.domain.enums.NotificationType;
import com.consultafacil.domain.port.out.notification.NotificationRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MarkNotificationAsReadServiceTest {

    @Mock
    NotificationRepositoryPort notificationRepository;

    @Mock
    NotificationMapper notificationMapper;

    MarkNotificationAsReadService service;

    User targetUser;
    Notification testNotification;

    @BeforeEach
    void setUp() {
        service = new MarkNotificationAsReadService(notificationRepository, notificationMapper);

        targetUser = User.builder()
                .id("user-1")
                .name("João Silva")
                .email("joao@example.com")
                .build();

        testNotification = Notification.builder()
                .id("notif-1")
                .type(NotificationType.APPOINTMENT_CONFIRMED)
                .title("Consulta Confirmada")
                .message("Sua consulta foi confirmada")
                .targetUser(targetUser)
                .status(NotificationStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void execute_marksPendingNotificationAsRead() {
        when(notificationRepository.findById("notif-1")).thenReturn(Optional.of(testNotification));

        NotificationResponseDTO mappedDto = NotificationResponseDTO.builder()
                .id("notif-1")
                .type(NotificationType.APPOINTMENT_CONFIRMED)
                .title("Consulta Confirmada")
                .status(NotificationStatus.READ)
                .build();

        when(notificationMapper.toResponseDTO(any(Notification.class))).thenReturn(mappedDto);

        NotificationResponseDTO result = service.execute("notif-1", "user-1");

        assertThat(result.getStatus()).isEqualTo(NotificationStatus.READ);
        verify(notificationRepository).save(testNotification);
        assertThat(testNotification.getStatus()).isEqualTo(NotificationStatus.READ);
    }

    @Test
    void execute_alreadyReadNotification_doesNotUpdateButReturnsIt() {
        testNotification.setStatus(NotificationStatus.READ);

        when(notificationRepository.findById("notif-1")).thenReturn(Optional.of(testNotification));

        NotificationResponseDTO mappedDto = NotificationResponseDTO.builder()
                .id("notif-1")
                .type(NotificationType.APPOINTMENT_CONFIRMED)
                .title("Consulta Confirmada")
                .status(NotificationStatus.READ)
                .build();

        when(notificationMapper.toResponseDTO(testNotification)).thenReturn(mappedDto);

        NotificationResponseDTO result = service.execute("notif-1", "user-1");

        assertThat(result.getStatus()).isEqualTo(NotificationStatus.READ);
        // save() should not be called if notification is already READ
        verify(notificationRepository).findById("notif-1");
    }

    @Test
    void execute_pendingInvite_staysPendingSoItCanStillBeAnswered() {
        testNotification.setType(NotificationType.RECEPTIONIST_INVITE);
        when(notificationRepository.findById("notif-1")).thenReturn(Optional.of(testNotification));

        service.execute("notif-1", "user-1");

        assertThat(testNotification.getStatus()).isEqualTo(NotificationStatus.PENDING);
    }

    @Test
    void execute_notificationNotFound_throwsResourceNotFoundException() {
        when(notificationRepository.findById("notif-999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("notif-999", "user-1"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Notification");
    }

    @Test
    void execute_userNotOwner_throwsBadRequestException() {
        User otherUser = User.builder().id("user-2").build();
        testNotification.setTargetUser(otherUser);

        when(notificationRepository.findById("notif-1")).thenReturn(Optional.of(testNotification));

        assertThatThrownBy(() -> service.execute("notif-1", "user-1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("do not have permission");
    }

    @Test
    void execute_mapsNotificationCorrectly() {
        LocalDateTime createdAt = LocalDateTime.now();
        testNotification.setCreatedAt(createdAt);

        when(notificationRepository.findById("notif-1")).thenReturn(Optional.of(testNotification));

        NotificationResponseDTO mappedDto = NotificationResponseDTO.builder()
                .id("notif-1")
                .type(NotificationType.APPOINTMENT_CONFIRMED)
                .title("Consulta Confirmada")
                .message("Sua consulta foi confirmada")
                .status(NotificationStatus.READ)
                .createdAt(createdAt)
                .build();

        when(notificationMapper.toResponseDTO(testNotification)).thenReturn(mappedDto);

        NotificationResponseDTO result = service.execute("notif-1", "user-1");

        assertThat(result.getId()).isEqualTo("notif-1");
        assertThat(result.getType()).isEqualTo(NotificationType.APPOINTMENT_CONFIRMED);
        assertThat(result.getTitle()).isEqualTo("Consulta Confirmada");
        assertThat(result.getMessage()).isEqualTo("Sua consulta foi confirmada");
        assertThat(result.getCreatedAt()).isEqualTo(createdAt);
    }
}
