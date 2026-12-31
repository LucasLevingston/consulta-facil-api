package com.saudefacil.application.scheduler;

import com.saudefacil.application.service.appointment.ExpireUnpaidOnlineAppointmentsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class UnpaidOnlineAppointmentScheduler {

    private final ExpireUnpaidOnlineAppointmentsService expireUnpaidOnlineAppointments;
    private final Clock clock;

    // Every 10 minutes, in the business timezone. An overlapping run cannot cancel a row twice: the
    // @Version check makes the second save fail, and the run is logged.
    @Scheduled(cron = "0 */10 * * * *", zone = "${app.business-timezone:America/Fortaleza}")
    public void expireUnpaidOnlineAppointments() {
        try {
            int cancelled = expireUnpaidOnlineAppointments.execute(LocalDateTime.now(clock));
            if (cancelled > 0) {
                log.info("[UnpaidOnline] {} online appointment(s) cancelled for non-payment", cancelled);
            }
        } catch (Exception e) {
            log.error("[UnpaidOnline] Expiry run failed: {}", e.getMessage(), e);
        }
    }
}
