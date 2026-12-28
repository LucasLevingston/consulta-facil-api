package com.saudefacil.application.port.in.user;

import com.saudefacil.api.dto.user.UpdateNotificationPreferencesDTO;
import com.saudefacil.api.dto.user.UserResponseDTO;

public interface UpdateNotificationPreferencesUseCase {
    UserResponseDTO execute(String userId, UpdateNotificationPreferencesDTO preferences);
}
