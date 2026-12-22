package com.consultafacil.application.service.notification;

import com.consultafacil.domain.enums.NotificationStatus;
import com.consultafacil.domain.port.out.notification.NotificationRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CountUnreadNotificationsServiceTest {

    @Mock
    NotificationRepositoryPort notificationRepository;

    CountUnreadNotificationsService service;

    @BeforeEach
    void setUp() {
        service = new CountUnreadNotificationsService(notificationRepository);
    }

    @Test
    void execute_returnsPendingNotificationCount() {
        when(notificationRepository.countByTargetUserIdAndStatusIn("user-1",
                List.of(NotificationStatus.PENDING)))
                .thenReturn(5L);

        long result = service.execute("user-1");

        assertThat(result).isEqualTo(5L);
        verify(notificationRepository).countByTargetUserIdAndStatusIn("user-1",
                List.of(NotificationStatus.PENDING));
    }

    @Test
    void execute_returnsZero_whenNoUnreadNotifications() {
        when(notificationRepository.countByTargetUserIdAndStatusIn("user-1",
                List.of(NotificationStatus.PENDING)))
                .thenReturn(0L);

        long result = service.execute("user-1");

        assertThat(result).isZero();
    }

    @Test
    void execute_returnsCorrectCountForMultipleUsers() {
        when(notificationRepository.countByTargetUserIdAndStatusIn("user-1",
                List.of(NotificationStatus.PENDING)))
                .thenReturn(3L);

        when(notificationRepository.countByTargetUserIdAndStatusIn("user-2",
                List.of(NotificationStatus.PENDING)))
                .thenReturn(7L);

        long resultUser1 = service.execute("user-1");
        long resultUser2 = service.execute("user-2");

        assertThat(resultUser1).isEqualTo(3L);
        assertThat(resultUser2).isEqualTo(7L);
    }

    @Test
    void execute_returnsLargeCount() {
        when(notificationRepository.countByTargetUserIdAndStatusIn("user-1",
                List.of(NotificationStatus.PENDING)))
                .thenReturn(1000L);

        long result = service.execute("user-1");

        assertThat(result).isEqualTo(1000L);
    }

    @Test
    void execute_queriesByPendingStatusOnly() {
        when(notificationRepository.countByTargetUserIdAndStatusIn("user-1",
                List.of(NotificationStatus.PENDING)))
                .thenReturn(2L);

        service.execute("user-1");

        verify(notificationRepository).countByTargetUserIdAndStatusIn("user-1",
                List.of(NotificationStatus.PENDING));
    }
}
