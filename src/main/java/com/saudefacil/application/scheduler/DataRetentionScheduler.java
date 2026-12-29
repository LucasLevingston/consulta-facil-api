package com.saudefacil.application.scheduler;

import com.saudefacil.application.port.in.user.AnonymizeUserUseCase;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataRetentionScheduler {

    private static final List<AppointmentStatus> ACTIVE_STATUSES = List.of(
            AppointmentStatus.PENDING,
            AppointmentStatus.CONFIRMED,
            AppointmentStatus.CHECKED_IN,
            AppointmentStatus.IN_PROGRESS
    );

    private final UserRepositoryPort userRepository;
    private final AppointmentRepositoryPort appointmentRepository;
    private final AnonymizeUserUseCase anonymizeUser;

    // Server zone, like the LocalDateTime.now() cutoff below (user dates are written with that same clock).
    @Scheduled(cron = "0 0 2 1 * *")
    @Transactional
    public void anonymizeInactiveUsers() {
        LocalDateTime cutoff = LocalDateTime.now().minusYears(5);
        List<User> candidates = userRepository.findByCreatedAtBeforeAndDeletedAtIsNull(cutoff);

        log.info("[DataRetention] Found {} user(s) eligible for anonymization (created over 5 years ago, not deleted)",
                candidates.size());

        for (User user : candidates) {
            try {
                if (isInactive(user, cutoff)) {
                    log.info("[DataRetention] Anonymizing user={}", user.getId());
                    anonymizeUser.execute(user.getId());
                }
            } catch (Exception e) {
                log.error("[DataRetention] Failed to anonymize user={}: {}", user.getId(), e.getMessage());
            }
        }
    }

    // The account's age alone says nothing about use: recent changes and appointments keep it,
    // and administrator accounts are never removed automatically.
    private boolean isInactive(User user, LocalDateTime cutoff) {
        return user.getRole() != UserRole.ADMIN
                && (user.getUpdatedAt() == null || user.getUpdatedAt().isBefore(cutoff))
                && !appointmentRepository.existsOpenOrRecentForUser(user.getId(), cutoff, ACTIVE_STATUSES);
    }
}
