package com.saudefacil.domain.port.out.notification;

import com.saudefacil.domain.entity.Notification;
import com.saudefacil.domain.enums.NotificationStatus;

import java.util.List;
import java.util.Optional;

public interface NotificationRepositoryPort {

    Notification save(Notification notification);

    Optional<Notification> findById(String id);

    List<Notification> findByTargetUserIdOrderByCreatedAtDesc(String userId);

    long countByTargetUserIdAndStatusIn(String userId, List<NotificationStatus> statuses);

    void markAllAsReadByUserId(String userId);

    void markNewMessagesAsReadByConversation(String userId, String conversationId);

    boolean existsByClinicIdAndProfessionalProfileIdAndStatus(
            String clinicId, String professionalProfileId, NotificationStatus status);

    boolean existsByClinicIdAndTargetUserIdAndTypeAndStatus(
            String clinicId, String targetUserId,
            com.saudefacil.domain.enums.NotificationType type, NotificationStatus status);
}
