package com.saudefacil.application.port.in.notification;

import com.saudefacil.api.dto.notification.NotificationResponseDTO;

import java.util.List;

public interface GetMyNotificationsUseCase {

    List<NotificationResponseDTO> execute(String userId);
}
