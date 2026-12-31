package com.saudefacil.application.scheduler;

import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.port.out.EmailPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionRenewalReminderScheduler {

    private final SubscriptionRepositoryPort subscriptionRepository;
    private final EmailPort emailPort;

    @Value("${app.url:http://localhost:3000}")
    private String appUrl;

    private static final Map<String, String> PLAN_LABELS = Map.of(
            "monthly",        "Plano Pro Mensal",
            "yearly",         "Plano Pro Anual",
            "clinic-monthly", "Plano Clínica Mensal",
            "clinic-yearly",  "Plano Clínica Anual");

    /** Daily at 09:00 — notify users whose subscription expires in 7 days. */
    @Scheduled(cron = "0 0 9 * * *")
    @Transactional(readOnly = true)
    public void sendRenewalReminders() {
        // One calendar day per run: a rolling 48h window sampled daily would hit each subscription twice.
        LocalDate expiryDay = LocalDate.now().plusDays(7);
        LocalDateTime from = expiryDay.atStartOfDay();
        LocalDateTime to   = expiryDay.plusDays(1).atStartOfDay().minus(1, ChronoUnit.MICROS);
        List<Subscription> expiringSoon = subscriptionRepository.findActiveExpiringBetween(from, to);
        if (expiringSoon.isEmpty()) return;

        if (!emailPort.isDeliveryEnabled()) {
            log.warn("[RenewalReminder] {} lembrete(s) NÃO enviado(s): nenhum provedor de e-mail configurado",
                expiringSoon.size());
            return;
        }

        log.info("[RenewalReminder] Sending reminder for {} subscription(s)", expiringSoon.size());
        for (Subscription subscription : expiringSoon) {
            if (subscription.isCancelAtPeriodEnd()) continue; // cancelled by the user: no renewal to remind
            sendReminder(subscription);
        }
    }

    private void sendReminder(Subscription subscription) {
        try {
            String email = subscription.getUser().getEmail();
            String name  = subscription.getUser().getName();
            String label = PLAN_LABELS.getOrDefault(subscription.getPlanId(), subscription.getPlanId());
            String manageUrl = appUrl + "/planos";
            emailPort.sendSubscriptionRenewalReminder(email, name, label, 7, manageUrl);
            log.info("[RenewalReminder] Reminder sent for userId={}", subscription.getUser().getId());
        } catch (Exception e) {
            log.error("[RenewalReminder] Failed to send reminder for subscription {}: {}",
                subscription.getId(), e.getMessage());
        }
    }
}
