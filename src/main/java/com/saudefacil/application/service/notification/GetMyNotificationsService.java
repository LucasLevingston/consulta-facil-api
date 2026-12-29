package com.saudefacil.application.service.notification;

import com.saudefacil.api.dto.notification.NotificationResponseDTO;
import com.saudefacil.domain.port.out.notification.NotificationRepositoryPort;
import com.saudefacil.application.port.in.notification.GetMyNotificationsUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GetMyNotificationsService implements GetMyNotificationsUseCase {

    private final NotificationRepositoryPort notificationRepository;
    private final NotificationMapper notificationMapper;

    @Transactional(readOnly = true)
    public List<NotificationResponseDTO> execute(String userId) {
        return notificationRepository.findByTargetUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(notificationMapper::toResponseDTO)
                .toList();
    }
}
