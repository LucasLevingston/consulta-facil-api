package com.saudefacil.application.service.notification;

import com.saudefacil.domain.enums.NotificationStatus;
import com.saudefacil.domain.port.out.notification.NotificationRepositoryPort;
import com.saudefacil.application.port.in.notification.CountUnreadNotificationsUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CountUnreadNotificationsService implements CountUnreadNotificationsUseCase {

    private final NotificationRepositoryPort notificationRepository;

    @Transactional(readOnly = true)
    public long execute(String userId) {
        return notificationRepository.countByTargetUserIdAndStatusIn(userId,
                List.of(NotificationStatus.PENDING));
    }
}
