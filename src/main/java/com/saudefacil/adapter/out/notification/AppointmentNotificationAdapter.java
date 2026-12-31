package com.saudefacil.adapter.out.notification;

import com.saudefacil.core.messaging.EventPublisher;
import com.saudefacil.domain.event.AppointmentCanceledEvent;
import com.saudefacil.domain.event.AppointmentConfirmedEvent;
import com.saudefacil.domain.event.AppointmentCreatedEvent;
import com.saudefacil.domain.event.AppointmentRescheduledEvent;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.Notification;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.NotificationType;
import com.saudefacil.domain.port.out.appointment.AppointmentNotificationPort;
import com.saudefacil.domain.port.out.notification.NotificationRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class AppointmentNotificationAdapter implements AppointmentNotificationPort {

    private final NotificationRepositoryPort notificationRepository;
    private final EventPublisher eventPublisher;

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm", Locale.forLanguageTag("pt-BR"));

    @Override
    public void notifyScheduled(Appointment appointment) {
        String patientName = appointment.getPatient().getUser().getName();
        String professionalName = appointment.getProfessional().getUser().getName();
        String dateStr = appointment.getScheduledAt().format(FMT);

        saveNotification(appointment.getPatient().getUser(), NotificationType.APPOINTMENT_SCHEDULED,
                "Consulta agendada",
                "Sua consulta com " + professionalName + " foi agendada para " + dateStr + ".");

        saveNotification(appointment.getProfessional().getUser(), NotificationType.APPOINTMENT_SCHEDULED,
                "Nova consulta",
                patientName + " agendou uma consulta para " + dateStr + ".");

        eventPublisher.publishAppointmentCreated(new AppointmentCreatedEvent(
                UUID.randomUUID().toString(),
                appointment.getId(),
                appointment.getPatient().getId(),
                patientName,
                appointment.getPatient().getUser().getEmail(),
                whatsappPhone(appointment.getPatient().getUser()),
                appointment.getProfessional().getId(),
                professionalName,
                appointment.getProfessional().getUser().getEmail(),
                whatsappPhone(appointment.getProfessional().getUser()),
                appointment.getScheduledAt(),
                appointment.getModality(),
                appointment.getPatient().getUser().isEmailNotificationsEnabled(),
                LocalDateTime.now().toString()
        ));
    }

    @Override
    public void notifyConfirmed(Appointment appointment) {
        String professionalName = appointment.getProfessional().getUser().getName();
        String dateStr = appointment.getScheduledAt().format(FMT);

        saveNotification(appointment.getPatient().getUser(), NotificationType.APPOINTMENT_CONFIRMED,
                "Consulta confirmada",
                "Sua consulta com " + professionalName + " em " + dateStr + " foi confirmada.");

        eventPublisher.publishAppointmentConfirmed(new AppointmentConfirmedEvent(
                UUID.randomUUID().toString(),
                appointment.getId(),
                appointment.getPatient().getId(),
                appointment.getPatient().getUser().getName(),
                appointment.getPatient().getUser().getEmail(),
                whatsappPhone(appointment.getPatient().getUser()),
                appointment.getProfessional().getId(),
                professionalName,
                appointment.getScheduledAt(),
                appointment.getModality(),
                appointment.getPatient().getUser().isEmailNotificationsEnabled(),
                LocalDateTime.now().toString()
        ));
    }

    @Override
    public void notifyCanceled(Appointment appointment) {
        String patientName = appointment.getPatient().getUser().getName();
        String professionalName = appointment.getProfessional().getUser().getName();
        String dateStr = appointment.getScheduledAt().format(FMT);

        saveNotification(appointment.getPatient().getUser(), NotificationType.APPOINTMENT_CANCELED,
                "Consulta cancelada",
                "Sua consulta com " + professionalName + " em " + dateStr + " foi cancelada.");

        saveNotification(appointment.getProfessional().getUser(), NotificationType.APPOINTMENT_CANCELED,
                "Consulta cancelada",
                "A consulta com " + patientName + " em " + dateStr + " foi cancelada.");

        eventPublisher.publishAppointmentCanceled(new AppointmentCanceledEvent(
                UUID.randomUUID().toString(),
                appointment.getId(),
                appointment.getPatient().getId(),
                patientName,
                appointment.getPatient().getUser().getEmail(),
                whatsappPhone(appointment.getPatient().getUser()),
                appointment.getProfessional().getId(),
                professionalName,
                appointment.getProfessional().getUser().getEmail(),
                whatsappPhone(appointment.getProfessional().getUser()),
                appointment.getScheduledAt(),
                appointment.getModality(),
                appointment.getCancellationReason(),
                appointment.getPatient().getUser().isEmailNotificationsEnabled(),
                LocalDateTime.now().toString()
        ));
    }

    @Override
    public void notifyRescheduled(Appointment appointment) {
        String patientName = appointment.getPatient().getUser().getName();
        String professionalName = appointment.getProfessional().getUser().getName();
        String dateStr = appointment.getScheduledAt().format(FMT);

        saveNotification(appointment.getPatient().getUser(), NotificationType.GENERAL,
                "Consulta remarcada",
                "Sua consulta com " + professionalName + " foi remarcada para " + dateStr + ".");

        saveNotification(appointment.getProfessional().getUser(), NotificationType.GENERAL,
                "Consulta remarcada",
                "A consulta com " + patientName + " foi remarcada para " + dateStr + ".");

        eventPublisher.publishAppointmentRescheduled(new AppointmentRescheduledEvent(
                UUID.randomUUID().toString(),
                appointment.getId(),
                appointment.getPatient().getId(),
                patientName,
                appointment.getPatient().getUser().getEmail(),
                whatsappPhone(appointment.getPatient().getUser()),
                appointment.getProfessional().getId(),
                professionalName,
                appointment.getProfessional().getUser().getEmail(),
                whatsappPhone(appointment.getProfessional().getUser()),
                appointment.getScheduledAt(),
                appointment.getModality(),
                appointment.getPatient().getUser().isEmailNotificationsEnabled(),
                LocalDateTime.now().toString()
        ));
    }

    @Override
    public void notifyPaidCanceledAppointment(Appointment appointment) {
        String patientName = appointment.getPatient().getUser().getName();
        String dateStr = appointment.getScheduledAt().format(FMT);

        saveNotification(appointment.getProfessional().getUser(), NotificationType.GENERAL,
                "Pagamento em consulta cancelada",
                "O pagamento de " + patientName + " referente à consulta de " + dateStr
                        + " foi aprovado depois do cancelamento. Estorne manualmente.");
    }

    @Override
    public void notifyManualRefundNeeded(Appointment appointment, String paymentId, String reason) {
        String patientName = appointment.getPatient().getUser().getName();
        String dateStr = appointment.getScheduledAt().format(FMT);
        String paymentRef = paymentId != null ? " (pagamento " + paymentId + ")" : "";

        saveNotification(appointment.getProfessional().getUser(), NotificationType.GENERAL,
                "Estorno manual necessário",
                "Pagamento de " + patientName + " referente à consulta de " + dateStr + paymentRef
                        + ": " + reason + ". Estorne manualmente.");
    }

    private void saveNotification(User user, NotificationType type, String title, String message) {
        try {
            notificationRepository.save(Notification.builder()
                    .type(type)
                    .title(title)
                    .message(message)
                    .targetUser(user)
                    .build());
        } catch (Exception e) {
            log.error("[Notification] Failed to save in-app notification: {}", e.getMessage());
        }
    }

    // Phones travel on the events only to reach WhatsApp; users who opted out get none (issue #5).
    private String whatsappPhone(User user) {
        return user.isWhatsappNotificationsEnabled() ? user.getPhone() : null;
    }
}
