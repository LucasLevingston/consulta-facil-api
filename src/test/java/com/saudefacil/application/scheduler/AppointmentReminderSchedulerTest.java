package com.saudefacil.application.scheduler;

import com.saudefacil.application.service.whatsapp.WhatsAppService;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentModality;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.port.out.EmailPort;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentReminderSchedulerTest {

    private static final ZoneId ZONE = ZoneId.of("America/Fortaleza");
    private static final LocalDate TOMORROW = LocalDate.of(2026, 12, 31);
    private static final LocalDateTime ELEVEN_TODAY = LocalDateTime.of(2026, 12, 30, 11, 0);

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock EmailPort emailPort;
    @Mock WhatsAppService whatsAppService;

    AppointmentReminderScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = schedulerAt(ELEVEN_TODAY);
        Mockito.lenient().when(emailPort.isDeliveryEnabled()).thenReturn(true);
        // Every reminder is claimed by this instance unless a test says otherwise.
        Mockito.lenient().when(appointmentRepository.claimReminder(anyString(), any())).thenReturn(true);
        Mockito.lenient().when(appointmentRepository.claimWhatsappReminder(anyString(), any())).thenReturn(true);
    }

    private AppointmentReminderScheduler schedulerAt(LocalDateTime businessTime) {
        Clock clock = Clock.fixed(businessTime.atZone(ZONE).toInstant(), ZONE);
        return new AppointmentReminderScheduler(appointmentRepository, emailPort, whatsAppService, clock);
    }

    private Appointment appointmentFor(User patientUser, int hour) {
        User doctor = User.builder().id("d").name("Dra. Ana").build();
        return Appointment.builder()
                .id("a-" + hour)
                .patient(PatientProfile.builder().id("p").user(patientUser).build())
                .professional(ProfessionalProfile.builder().id("pr").user(doctor).build())
                .scheduledAt(TOMORROW.atTime(hour, 30))
                .modality(AppointmentModality.ONLINE)
                .build();
    }

    private void tomorrowsAppointmentsAre(Appointment... appointments) {
        when(appointmentRepository.findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(any(), any(), any()))
                .thenReturn(List.of(appointments));
    }

    @Test
    void remindsTomorrowsConfirmedAndPendingAppointmentsByEmailAndWhatsApp() {
        User patient = User.builder().id("u").name("João").email("joao@example.com").phone("+5511900000000").build();
        tomorrowsAppointmentsAre(appointmentFor(patient, 9));

        scheduler.sendDailyReminders();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<AppointmentStatus>> statuses = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<LocalDateTime> start = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(appointmentRepository).findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                statuses.capture(), start.capture(), any());
        assertThat(statuses.getValue()).containsExactlyInAnyOrder(AppointmentStatus.CONFIRMED, AppointmentStatus.PENDING);
        assertThat(start.getValue().toLocalDate()).isEqualTo(TOMORROW);
        verify(appointmentRepository).claimReminder("a-9", ELEVEN_TODAY);
        verify(appointmentRepository).claimWhatsappReminder("a-9", ELEVEN_TODAY);
        verify(emailPort).sendAppointmentReminder("joao@example.com", "João", "Dra. Ana", "09:30", "ONLINE");
        verify(whatsAppService).sendMessage(eq("+5511900000000"), eq(
                "Olá João! ⏰ Lembrete: sua consulta com Dra. Ana é amanhã às 09:30."));
    }

    @Test
    void appointmentBookedAfterTheFirstPassIsRemindedByALaterPass() {
        // Booked after the 11:00 pass: it is still listed for tomorrow, so a pass at 15:00 sends it.
        User patient = User.builder().id("u").name("João").email("joao@example.com").phone("+5511900000000").build();
        tomorrowsAppointmentsAre(appointmentFor(patient, 18));

        schedulerAt(LocalDateTime.of(2026, 12, 30, 15, 0)).sendDailyReminders();

        verify(appointmentRepository).claimReminder("a-18", LocalDateTime.of(2026, 12, 30, 15, 0));
        verify(emailPort).sendAppointmentReminder(eq("joao@example.com"), anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void sendsNothingBeforeElevenInTheMorning() {
        scheduler = schedulerAt(LocalDateTime.of(2026, 12, 30, 10, 45));

        scheduler.sendDailyReminders();

        verifyNoInteractions(appointmentRepository, emailPort, whatsAppService);
    }

    @Test
    void appointmentAlreadyClaimedByAnotherReplicaIsNotSentAgain() {
        User patient = User.builder().id("u").name("João").email("joao@example.com").phone("+5511900000000").build();
        tomorrowsAppointmentsAre(appointmentFor(patient, 9));
        when(appointmentRepository.claimReminder(anyString(), any())).thenReturn(false);
        when(appointmentRepository.claimWhatsappReminder(anyString(), any())).thenReturn(false);

        scheduler.sendDailyReminders();

        verify(emailPort, never()).sendAppointmentReminder(anyString(), anyString(), anyString(), anyString(), anyString());
        verify(whatsAppService, never()).sendMessage(anyString(), anyString());
    }

    @Test
    void emailRetryDoesNotSendWhatsAppAgainWhenItWasAlreadySent() {
        // An earlier pass had no e-mail provider: WhatsApp went out and its claim stayed. This pass delivers the e-mail.
        User patient = User.builder().id("u").name("João").email("joao@example.com").phone("+5511900000000").build();
        tomorrowsAppointmentsAre(appointmentFor(patient, 9));
        when(appointmentRepository.claimWhatsappReminder(anyString(), any())).thenReturn(false);

        scheduler.sendDailyReminders();

        verify(emailPort).sendAppointmentReminder(anyString(), anyString(), anyString(), anyString(), anyString());
        verify(whatsAppService, never()).sendMessage(anyString(), anyString());
    }

    @Test
    void skipsWhatsAppForPatientsWhoOptedOut() {
        User patient = User.builder().id("u").name("João").email("joao@example.com").phone("+5511900000000")
                .whatsappNotificationsEnabled(false).build();
        tomorrowsAppointmentsAre(appointmentFor(patient, 9));

        scheduler.sendDailyReminders();

        verify(emailPort).sendAppointmentReminder(anyString(), anyString(), anyString(), anyString(), anyString());
        verify(whatsAppService, never()).sendMessage(anyString(), anyString());
    }

    @Test
    void skipsEmailForPatientsWhoOptedOutOfEmailNotifications() {
        User patient = User.builder().id("u").name("João").email("joao@example.com").phone("+5511900000000")
                .emailNotificationsEnabled(false).build();
        tomorrowsAppointmentsAre(appointmentFor(patient, 9));

        scheduler.sendDailyReminders();

        verify(emailPort, never()).sendAppointmentReminder(anyString(), anyString(), anyString(), anyString(), anyString());
        verify(whatsAppService).sendMessage(anyString(), anyString());
    }

    @Test
    void sendsNothingWhenThereAreNoAppointmentsTomorrow() {
        tomorrowsAppointmentsAre();

        scheduler.sendDailyReminders();

        verify(appointmentRepository, never()).claimReminder(anyString(), any());
        verifyNoInteractions(emailPort, whatsAppService);
    }

    @Test
    void oneFailingReminderDoesNotStopTheOthers() {
        User first = User.builder().id("u1").name("João").email("joao@example.com").phone("+551190").build();
        User second = User.builder().id("u2").name("Maria").email("maria@example.com").phone("+551191").build();
        tomorrowsAppointmentsAre(appointmentFor(first, 9), appointmentFor(second, 10));
        doThrow(new RuntimeException("SES down")).when(emailPort)
                .sendAppointmentReminder(eq("joao@example.com"), anyString(), anyString(), anyString(), anyString());

        scheduler.sendDailyReminders();

        verify(emailPort, times(2)).sendAppointmentReminder(anyString(), anyString(), anyString(), anyString(), anyString());
        verify(whatsAppService).sendMessage(eq("+551191"), anyString());
        verify(appointmentRepository).releaseReminder("a-9");
        verify(appointmentRepository, never()).releaseReminder("a-10");
    }

    @Test
    void doesNotSendEmailWhenNoProviderIsConfigured_andGivesTheClaimBack_butStillSendsWhatsApp() {
        User patient = User.builder().id("u").name("João").email("joao@example.com").phone("+5511900000000").build();
        when(emailPort.isDeliveryEnabled()).thenReturn(false);
        tomorrowsAppointmentsAre(appointmentFor(patient, 9));

        scheduler.sendDailyReminders();

        verify(emailPort, never()).sendAppointmentReminder(anyString(), anyString(), anyString(), anyString(), anyString());
        verify(appointmentRepository).releaseReminder("a-9");
        verify(whatsAppService).sendMessage(eq("+5511900000000"), anyString());
    }

    @Test
    void emailDelivered_keepsTheClaim() {
        User patient = User.builder().id("u").name("João").email("joao@example.com").phone("+5511900000000").build();
        tomorrowsAppointmentsAre(appointmentFor(patient, 9));

        scheduler.sendDailyReminders();

        verify(appointmentRepository, never()).releaseReminder(anyString());
        verify(whatsAppService).sendMessage(anyString(), anyString());
    }
}
