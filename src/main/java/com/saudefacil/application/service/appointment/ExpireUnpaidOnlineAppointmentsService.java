package com.saudefacil.application.service.appointment;

import com.saudefacil.application.observability.BusinessMetrics;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.enums.ProcedureRequestStatus;
import com.saudefacil.domain.port.out.appointment.AppointmentNotificationPort;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.procedurerequest.ProcedureRequestRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cancels online-payment appointments that were never paid. The row is kept, only its status changes, so
 * the slot is free again. A payment approved later is refunded by the payment webhook, because the
 * appointment is then CANCELED.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExpireUnpaidOnlineAppointmentsService {

    static final Duration PAYMENT_WINDOW = Duration.ofHours(24);
    static final String REASON_PAYMENT_WINDOW =
            "Cancelada automaticamente: o pagamento online não foi confirmado em 24 horas.";
    static final String REASON_START_PASSED =
            "Cancelada automaticamente: o horário da consulta passou sem pagamento online confirmado.";

    private final AppointmentRepositoryPort appointmentRepository;
    private final AppointmentNotificationPort appointmentNotification;
    private final ProcedureRequestRepositoryPort procedureRequestRepository;
    private final BusinessMetrics businessMetrics;

    /** Returns how many appointments were cancelled. Pay-at-clinic appointments are never selected. */
    @Transactional
    public int execute(LocalDateTime now) {
        List<Appointment> due = appointmentRepository.findUnpaidOnlineAppointmentsDue(
                now.minus(PAYMENT_WINDOW), now);
        for (Appointment appointment : due) {
            appointment.cancel(reasonFor(appointment, now));
            Appointment saved = appointmentRepository.save(appointment);
            releaseProcedureRequest(saved.getId());
            appointmentNotification.notifyCanceled(saved);
            businessMetrics.recordAppointmentCanceled();
            log.info("[UnpaidOnline] Appointment {} cancelled: online payment not confirmed", saved.getId());
        }
        return due.size();
    }

    private String reasonFor(Appointment appointment, LocalDateTime now) {
        return appointment.getScheduledAt().isBefore(now) ? REASON_START_PASSED : REASON_PAYMENT_WINDOW;
    }

    private void releaseProcedureRequest(String appointmentId) {
        procedureRequestRepository.findByAppointmentId(appointmentId)
                .filter(request -> request.getStatus() == ProcedureRequestStatus.SCHEDULED)
                .ifPresent(request -> {
                    request.setAppointment(null);
                    request.setStatus(ProcedureRequestStatus.PENDING);
                    procedureRequestRepository.save(request);
                });
    }
}
