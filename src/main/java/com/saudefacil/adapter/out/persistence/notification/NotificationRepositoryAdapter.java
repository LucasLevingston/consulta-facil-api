package com.saudefacil.adapter.out.persistence.notification;

import com.saudefacil.domain.entity.Notification;
import com.saudefacil.domain.enums.NotificationStatus;
import com.saudefacil.domain.port.out.notification.NotificationRepositoryPort;
import com.saudefacil.domain.repository.notification.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class NotificationRepositoryAdapter implements NotificationRepositoryPort {

    private final NotificationRepository notificationRepository;

    @Override
    public Notification save(Notification notification) {
        return notificationRepository.save(notification);
    }

    @Override
    public Optional<Notification> findById(String id) {
        return notificationRepository.findById(id);
    }

    @Override
    public List<Notification> findByTargetUserIdOrderByCreatedAtDesc(String userId) {
        return notificationRepository.findByTargetUserIdOrderByCreatedAtDesc(userId);
    }

    @Override
    public long countByTargetUserIdAndStatusIn(String userId, List<NotificationStatus> statuses) {
        return notificationRepository.countByTargetUserIdAndStatusIn(userId, statuses);
    }

    @Override
    public void markAllAsReadByUserId(String userId) {
        notificationRepository.markAllAsReadByUserId(userId);
    }

    @Override
    public void markNewMessagesAsReadByConversation(String userId, String conversationId) {
        notificationRepository.markNewMessagesAsReadByConversation(userId, conversationId);
    }

    @Override
    public boolean existsByClinicIdAndProfessionalProfileIdAndStatus(
            String clinicId, String professionalProfileId, NotificationStatus status) {
        return notificationRepository.existsByClinicIdAndProfessionalProfileIdAndStatus(
                clinicId, professionalProfileId, status);
    }

    @Override
    public boolean existsByClinicIdAndTargetUserIdAndTypeAndStatus(
            String clinicId, String targetUserId,
            com.saudefacil.domain.enums.NotificationType type, NotificationStatus status) {
        return notificationRepository.existsByClinicIdAndTargetUserIdAndTypeAndStatus(
                clinicId, targetUserId, type, status);
    }
}
