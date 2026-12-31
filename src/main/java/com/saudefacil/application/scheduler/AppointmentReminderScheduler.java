package com.saudefacil.application.scheduler;

import com.saudefacil.application.service.whatsapp.WhatsAppService;
import com.saudefacil.domain.port.out.EmailPort;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Slf4j
@Component
@RequiredArgsConstructor
public class AppointmentReminderScheduler {

    /** Reminders for tomorrow are sent from this time of day on. */
    private static final LocalTime REMINDERS_FROM = LocalTime.of(11, 0);

    private final AppointmentRepositoryPort appointmentRepository;
    private final EmailPort emailService;
    private final WhatsAppService whatsAppService;
    private final Clock clock;

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("pt-BR"));

    // Every 15 minutes from 11:00 on, in the business timezone. Each reminder is claimed in the database
    // before it is sent, so replicas running this at the same time send it only once, and an appointment
    // booked after the first pass is picked up by a later one.
    @Scheduled(cron = "0 */15 * * * *", zone = "${app.business-timezone:America/Fortaleza}")
    public void sendDailyReminders() {
        LocalDateTime now = LocalDateTime.now(clock);
        if (now.toLocalTime().isBefore(REMINDERS_FROM)) {
            return;
        }
        LocalDate tomorrow = now.toLocalDate().plusDays(1);
        LocalDateTime start = tomorrow.atStartOfDay();
        LocalDateTime end = tomorrow.atTime(23, 59, 59);

        List<Appointment> appointments = appointmentRepository
                .findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                        List.of(AppointmentStatus.CONFIRMED, AppointmentStatus.PENDING),
                        start, end);

        log.info("[Reminder] Checking reminders for {} appointments on {}", appointments.size(), tomorrow);

        for (Appointment appt : appointments) {
            // The channels are independent: each one has its own claim, so an e-mail that is not delivered does
            // not hold WhatsApp back, and a retry of the e-mail never sends WhatsApp again.
            try {
                claimAndSendEmail(appt, now);
            } catch (Exception e) {
                log.error("[Reminder] Failed to send e-mail reminder for appointment {}: {}", appt.getId(), e.getMessage());
            }
            try {
                claimAndSendWhatsApp(appt, now);
            } catch (Exception e) {
                log.error("[Reminder] Failed to send WhatsApp reminder for appointment {}: {}", appt.getId(), e.getMessage());
            }
        }
    }

    private void claimAndSendEmail(Appointment appt, LocalDateTime now) {
        if (!appointmentRepository.claimReminder(appt.getId(), now)) {
            log.debug("[Reminder] E-mail of appointment {} already claimed", appt.getId());
            return;
        }
        if (!sendEmailReminder(appt)) {
            // Not delivered: the claim goes back so a later pass retries it.
            appointmentRepository.releaseReminder(appt.getId());
        }
    }

    private void claimAndSendWhatsApp(Appointment appt, LocalDateTime now) {
        User patient = appt.getPatient().getUser();
        if (!patient.isWhatsappNotificationsEnabled()) {
            return;
        }
        // Claimed once and not given back: a retry is never sent again, so the patient gets one WhatsApp.
        if (!appointmentRepository.claimWhatsappReminder(appt.getId(), now)) {
            log.debug("[Reminder] WhatsApp of appointment {} already claimed", appt.getId());
            return;
        }
        String profName = appt.getProfessional().getUser().getName();
        String timeStr  = appt.getScheduledAt().format(FMT);
        whatsAppService.sendMessage(patient.getPhone(),
                "Olá " + patient.getName() + "! ⏰ Lembrete: sua consulta com " + profName
                        + " é amanhã às " + timeStr + ".");
    }

    /** Returns false when the e-mail was required but not delivered. */
    private boolean sendEmailReminder(Appointment appt) {
        User patientUser = appt.getPatient().getUser();
        if (!patientUser.isEmailNotificationsEnabled()) {
            log.debug("[Reminder] Email opted out for appointment {}", appt.getId());
            return true;
        }
        if (!emailService.isDeliveryEnabled()) {
            log.error("[Reminder] E-mail do lembrete da consulta {} NÃO enviado: nenhum provedor de e-mail configurado (defina SMTP_HOST); será tentado de novo",
                    appt.getId());
            return false;
        }
        String profName = appt.getProfessional().getUser().getName();
        String timeStr  = appt.getScheduledAt().format(FMT);
        String modality = appt.getModality() != null ? appt.getModality().name() : "";
        try {
            emailService.sendAppointmentReminder(patientUser.getEmail(), patientUser.getName(), profName, timeStr, modality);
            return true;
        } catch (RuntimeException e) {
            log.error("[Reminder] E-mail do lembrete da consulta {} falhou; será tentado de novo: {}", appt.getId(), e.getMessage());
            return false;
        }
    }
}
