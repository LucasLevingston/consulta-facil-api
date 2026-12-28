package com.saudefacil.application.port.in.notification;

import com.saudefacil.api.dto.notification.NotificationResponseDTO;

public interface MarkNotificationAsReadUseCase {

    NotificationResponseDTO execute(String notificationId, String userId);
}
