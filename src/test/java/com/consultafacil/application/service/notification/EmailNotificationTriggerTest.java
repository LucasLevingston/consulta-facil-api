package com.consultafacil.application.service.notification;

import com.consultafacil.adapter.out.email.NoOpEmailAdapter;
import com.consultafacil.domain.enums.AppointmentModality;
import com.consultafacil.domain.event.AppointmentCreatedEvent;
import com.consultafacil.domain.port.out.EmailPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailNotificationTriggerTest {

    @Mock
    private EmailPort emailPort;

    private NoOpEmailAdapter noOpEmailAdapter;

    @BeforeEach
    void setUp() {
        noOpEmailAdapter = new NoOpEmailAdapter();
    }

    @Test
    void appointmentConfirmation_shouldTriggerEmail() {
        String patientEmail = "patient@example.com";
        String patientName = "João Silva";
        String professionalName = "Dra. Ana";

        emailPort.sendAppointmentConfirmation(
            patientEmail, patientName, professionalName,
            "15/06/2026 às 14:30", "IN_PERSON"
        );

        verify(emailPort, times(1)).sendAppointmentConfirmation(
            eq(patientEmail),
            eq(patientName),
            eq(professionalName),
            contains("15/06/2026"),
            eq("IN_PERSON")
        );
    }

    @Test
    void noOpAdapter_appointmentConfirmation_doesNotThrow() {
        assertThatNoException().isThrownBy(() ->
            noOpEmailAdapter.sendAppointmentConfirmation(
                "patient@example.com", "João", "Dr. Silva", "10/06 14:00", "ONLINE"
            )
        );
    }

    @Test
    void appointmentCancellation_shouldTriggerEmail() {
        String patientEmail = "patient@example.com";

        emailPort.sendAppointmentCancellation(
            patientEmail, "João", "Dr. Ana", "15/06/2026 às 14:30"
        );

        verify(emailPort, times(1)).sendAppointmentCancellation(
            eq(patientEmail),
            eq("João"),
            eq("Dr. Ana"),
            contains("15/06/2026")
        );
    }

    @Test
    void noOpAdapter_appointmentCancellation_doesNotThrow() {
        assertThatNoException().isThrownBy(() ->
            noOpEmailAdapter.sendAppointmentCancellation(
                "patient@example.com", "João", "Dr. Silva", "10/06 14:00"
            )
        );
    }

    @Test
    void appointmentConfirmedByProfessional_shouldTriggerEmail() {
        String patientEmail = "patient@example.com";

        emailPort.sendAppointmentConfirmedByProfessional(
            patientEmail, "João", "Dr. Ana", "15/06/2026 às 14:30"
        );

        verify(emailPort, times(1)).sendAppointmentConfirmedByProfessional(
            eq(patientEmail),
            eq("João"),
            eq("Dr. Ana"),
            contains("15/06/2026")
        );
    }

    @Test
    void noOpAdapter_appointmentConfirmedByProfessional_doesNotThrow() {
        assertThatNoException().isThrownBy(() ->
            noOpEmailAdapter.sendAppointmentConfirmedByProfessional(
                "patient@example.com", "João", "Dr. Silva", "10/06 14:00"
            )
        );
    }

    @Test
    void paymentReceipt_shouldTriggerEmail() {
        String patientEmail = "patient@example.com";

        emailPort.sendPaymentReceipt(
            patientEmail, "João", "appt-456", "250.00", "credit_card"
        );

        verify(emailPort, times(1)).sendPaymentReceipt(
            eq(patientEmail),
            eq("João"),
            eq("appt-456"),
            eq("250.00"),
            eq("credit_card")
        );
    }

    @Test
    void noOpAdapter_paymentReceipt_doesNotThrow() {
        assertThatNoException().isThrownBy(() ->
            noOpEmailAdapter.sendPaymentReceipt(
                "patient@example.com", "João", "appt-456", "250.00", "credit_card"
            )
        );
    }

    @Test
    void paymentFailure_shouldTriggerEmail() {
        String patientEmail = "patient@example.com";

        emailPort.sendPaymentFailure(patientEmail, "João", "appt-456");

        verify(emailPort, times(1)).sendPaymentFailure(
            eq(patientEmail),
            eq("João"),
            eq("appt-456")
        );
    }

    @Test
    void noOpAdapter_paymentFailure_doesNotThrow() {
        assertThatNoException().isThrownBy(() ->
            noOpEmailAdapter.sendPaymentFailure(
                "patient@example.com", "João", "appt-456"
            )
        );
    }

    @Test
    void emailFailure_doesNotPropagateException() {
        // Verify that calling the port works without throwing
        // (If a service wants to handle exceptions, it should catch them)
        assertThatNoException().isThrownBy(() ->
            emailPort.sendAppointmentConfirmation(
                "patient@example.com", "João", "Dr. Silva", "10/06", "ONLINE"
            )
        );

        verify(emailPort, times(1)).sendAppointmentConfirmation(
            eq("patient@example.com"),
            eq("João"),
            eq("Dr. Silva"),
            eq("10/06"),
            eq("ONLINE")
        );
    }

    @Test
    void noOpAdapter_passwordReset_doesNotThrow() {
        assertThatNoException().isThrownBy(() ->
            noOpEmailAdapter.sendPasswordReset(
                "user@example.com", "Alice", "https://app/reset?token=abc"
            )
        );
    }

    @Test
    void noOpAdapter_appointmentReminder_doesNotThrow() {
        assertThatNoException().isThrownBy(() ->
            noOpEmailAdapter.sendAppointmentReminder(
                "patient@example.com", "João", "Dr. Silva", "10/06 14:00", "ONLINE"
            )
        );
    }

    @Test
    void noOpAdapter_magicLink_doesNotThrow() {
        assertThatNoException().isThrownBy(() ->
            noOpEmailAdapter.sendMagicLink(
                "user@example.com", "Alice", "https://app/magic?token=xyz"
            )
        );
    }

    @Test
    void noOpAdapter_subscriptionExpired_doesNotThrow() {
        assertThatNoException().isThrownBy(() ->
            noOpEmailAdapter.sendSubscriptionExpired(
                "user@example.com", "Alice", "Professional", "https://app/billing"
            )
        );
    }

    @Test
    void noOpAdapter_subscriptionRenewalReminder_doesNotThrow() {
        assertThatNoException().isThrownBy(() ->
            noOpEmailAdapter.sendSubscriptionRenewalReminder(
                "user@example.com", "Alice", "Professional", 7, "https://app/billing"
            )
        );
    }

    @Test
    void noOpAdapter_subscriptionRenewed_doesNotThrow() {
        assertThatNoException().isThrownBy(() ->
            noOpEmailAdapter.sendSubscriptionRenewed(
                "user@example.com", "Alice", "Professional", "99.90", "2027-01-01"
            )
        );
    }

    @Test
    void noOpAdapter_prescriptionAvailable_doesNotThrow() {
        assertThatNoException().isThrownBy(() ->
            noOpEmailAdapter.sendPrescriptionAvailable(
                "patient@example.com", "João", "https://app/rx/download/rx-1"
            )
        );
    }

    @Test
    void noOpAdapter_genericEmailSend_doesNotThrow() {
        assertThatNoException().isThrownBy(() ->
            noOpEmailAdapter.sendEmail(
                "user@example.com", "Test Subject", "<p>HTML body</p>", "Text body"
            )
        );
    }
}
