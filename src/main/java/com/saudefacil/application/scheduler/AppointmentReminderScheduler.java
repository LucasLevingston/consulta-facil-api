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
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Slf4j
@Component
@RequiredArgsConstructor
public class AppointmentReminderScheduler {

    private final AppointmentRepositoryPort appointmentRepository;
    private final EmailPort emailService;
    private final WhatsAppService whatsAppService;
    private final Clock clock;

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("pt-BR"));

    // Every day at 11:00 in the business timezone
    @Scheduled(cron = "0 0 11 * * *", zone = "${app.business-timezone:America/Fortaleza}")
    public void sendDailyReminders() {
        LocalDate tomorrow = LocalDate.now(clock).plusDays(1);
        LocalDateTime start = tomorrow.atStartOfDay();
        LocalDateTime end = tomorrow.atTime(23, 59, 59);

        List<Appointment> appointments = appointmentRepository
                .findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                        List.of(AppointmentStatus.CONFIRMED, AppointmentStatus.PENDING),
                        start, end);

        log.info("[Reminder] Sending reminders for {} appointments on {}", appointments.size(), tomorrow);

        for (Appointment appt : appointments) {
            try {
                String patientEmail = appt.getPatient().getUser().getEmail();
                String patientName  = appt.getPatient().getUser().getName();
                String profName     = appt.getProfessional().getUser().getName();
                String timeStr      = appt.getScheduledAt().format(FMT);
                String modality     = appt.getModality() != null ? appt.getModality().name() : "";

                User patientUser = appt.getPatient().getUser();
                if (!patientUser.isEmailNotificationsEnabled()) {
                    log.debug("[Reminder] Email opted out for appointment {}", appt.getId());
                } else if (!emailService.isDeliveryEnabled()) {
                    log.warn("[Reminder] E-mail do lembrete da consulta {} NÃO enviado: nenhum provedor de e-mail configurado",
                            appt.getId());
                } else {
                    emailService.sendAppointmentReminder(patientEmail, patientName, profName, timeStr, modality);
                }
                sendWhatsAppReminder(patientUser, patientName, profName, timeStr);
            } catch (Exception e) {
                log.error("[Reminder] Failed to send reminder for appointment {}: {}", appt.getId(), e.getMessage());
            }
        }
    }

    private void sendWhatsAppReminder(User patient, String patientName, String professionalName, String time) {
        if (!patient.isWhatsappNotificationsEnabled()) return;
        whatsAppService.sendMessage(patient.getPhone(),
                "Olá " + patientName + "! ⏰ Lembrete: sua consulta com " + professionalName
                        + " é amanhã às " + time + ".");
    }
}
