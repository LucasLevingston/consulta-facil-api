package com.saudefacil.application.service.user;

import com.saudefacil.api.dto.user.UpdateNotificationPreferencesDTO;
import com.saudefacil.api.dto.user.UserResponseDTO;
import com.saudefacil.application.port.in.user.UpdateNotificationPreferencesUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateNotificationPreferencesService implements UpdateNotificationPreferencesUseCase {

    private final UserRepositoryPort userRepository;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public UserResponseDTO execute(String userId, UpdateNotificationPreferencesDTO preferences) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        user.setWhatsappNotificationsEnabled(preferences.getWhatsappNotificationsEnabled());
        if (preferences.getEmailNotificationsEnabled() != null) {
            user.setEmailNotificationsEnabled(preferences.getEmailNotificationsEnabled());
        }
        return userMapper.toResponseDTO(userRepository.save(user));
    }
}
