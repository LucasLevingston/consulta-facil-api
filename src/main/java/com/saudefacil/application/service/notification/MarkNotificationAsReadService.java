package com.saudefacil.application.service.notification;

import com.saudefacil.api.dto.notification.NotificationResponseDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Notification;
import com.saudefacil.domain.enums.NotificationStatus;
import com.saudefacil.domain.port.out.notification.NotificationRepositoryPort;
import com.saudefacil.application.port.in.notification.MarkNotificationAsReadUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MarkNotificationAsReadService implements MarkNotificationAsReadUseCase {

    private final NotificationRepositoryPort notificationRepository;
    private final NotificationMapper notificationMapper;

    @Transactional
    public NotificationResponseDTO execute(String notificationId, String userId) {
        Notification notification = getAndValidate(notificationId, userId);
        if (notification.getStatus() == NotificationStatus.PENDING && !notification.isInvite()) {
            notification.setStatus(NotificationStatus.READ);
            notificationRepository.save(notification);
        }
        return notificationMapper.toResponseDTO(notification);
    }

    private Notification getAndValidate(String notificationId, String userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        if (!notification.getTargetUser().getId().equals(userId)) {
            throw new BadRequestException("You do not have permission to access this notification");
        }
        return notification;
    }
}
