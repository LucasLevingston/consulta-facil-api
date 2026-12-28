package com.saudefacil.application.port.in.clinic;

import com.saudefacil.api.dto.notification.NotificationResponseDTO;

public interface DeclineInviteUseCase {

    NotificationResponseDTO execute(String notificationId, String userId);
}
