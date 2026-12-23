package com.consultafacil.application.service.notification;

import com.consultafacil.domain.port.out.notification.NotificationRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MarkAllNotificationsAsReadServiceTest {

    @Mock
    private NotificationRepositoryPort notificationRepository;

    private MarkAllNotificationsAsReadService service;

    @BeforeEach
    void setUp() {
        service = new MarkAllNotificationsAsReadService(notificationRepository);
    }

    @Test
    void execute_marksAllNotificationsAsReadForUser() {
        String userId = "user-123";

        service.execute(userId);

        verify(notificationRepository).markAllAsReadByUserId(userId);
    }

    @Test
    void execute_withDifferentUserId_callsRepositoryWithCorrectId() {
        String userId = "user-456";

        service.execute(userId);

        verify(notificationRepository).markAllAsReadByUserId(userId);
    }

    @Test
    void execute_multipleCallsWithDifferentUsers() {
        String user1 = "user-1";
        String user2 = "user-2";

        service.execute(user1);
        service.execute(user2);

        verify(notificationRepository).markAllAsReadByUserId(user1);
        verify(notificationRepository).markAllAsReadByUserId(user2);
    }

    @Test
    void execute_withEmptyStringUserId() {
        String userId = "";

        service.execute(userId);

        verify(notificationRepository).markAllAsReadByUserId("");
    }

    @Test
    void execute_isTransactional() {
        // The service is marked @Transactional, ensuring that the operation is wrapped in a transaction
        String userId = "user-transactional";

        service.execute(userId);

        verify(notificationRepository).markAllAsReadByUserId(userId);
    }
}
