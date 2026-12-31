package com.saudefacil.application.service.appointment;

import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.resources.payment.Payment;
import com.saudefacil.application.observability.BusinessMetrics;
import com.saudefacil.core.messaging.EventPublisher;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.appointment.AppointmentNotificationPort;
import com.saudefacil.domain.port.out.appointment.AppointmentPaymentRefundPort;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@DisplayName("HandleAppointmentPaymentWebhookService: payment for a canceled appointment")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class HandleAppointmentPaymentWebhookCanceledTest {

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock BusinessMetrics businessMetrics;
    @Mock EventPublisher eventPublisher;
    @Mock AppointmentNotificationPort appointmentNotification;
    @Mock AppointmentPaymentRefundPort refundPort;

    @InjectMocks HandleAppointmentPaymentWebhookService service;

    Appointment canceled;

    @BeforeEach
    void setUp() {
        User pUser = User.builder().id("u-1").email("p@e.com").name("João").password("x").role(UserRole.PATIENT).build();
        PatientProfile patient = new PatientProfile(); patient.setId("pp-1"); patient.setUser(pUser);
        User dUser = User.builder().id("u-2").email("d@e.com").name("Dra.").password("x").role(UserRole.PROFESSIONAL).build();
        ProfessionalProfile prof = new ProfessionalProfile(); prof.setId("pr-1"); prof.setUser(dUser);

        canceled = new Appointment();
        canceled.setId("appt-1");
        canceled.setPatient(patient);
        canceled.setProfessional(prof);
        canceled.setScheduledAt(LocalDateTime.of(2027, 1, 10, 9, 0));
        canceled.setStatus(AppointmentStatus.CANCELED);
        canceled.setPaymentStatus(AppointmentPaymentStatus.UNPAID);
        canceled.setPaymentAmount(new BigDecimal("250.00"));

        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(canceled));
        when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private void receiveApprovedPayment(String transactionAmount) {
        Payment payment = mock(Payment.class);
        when(payment.getStatus()).thenReturn("approved");
        when(payment.getExternalReference()).thenReturn("appointment|appt-1");
        when(payment.getTransactionAmount()).thenReturn(new BigDecimal(transactionAmount));
        try (MockedConstruction<PaymentClient> mocked = mockConstruction(PaymentClient.class,
                (client, ctx) -> when(client.get(anyLong())).thenReturn(payment))) {
            service.execute(Map.of("type", "payment", "data", Map.of("id", "99999")));
        }
    }

    @Test
    @DisplayName("Records the payment, publishes no confirmation, and requests an automatic refund with a per-payment key")
    void approvedPaymentForCanceled_recordsPaymentAndRequestsRefund() {
        receiveApprovedPayment("250.00");

        assertThat(canceled.getPaymentStatus()).isEqualTo(AppointmentPaymentStatus.PAID);
        assertThat(canceled.getPaymentId()).isEqualTo("99999");
        assertThat(canceled.getStatus()).isEqualTo(AppointmentStatus.CANCELED);
        verify(appointmentRepository).save(canceled);
        verify(refundPort).refund("99999", "appointment-refund-99999");
        verify(eventPublisher, never()).publishPaymentSucceeded(any());
        verify(eventPublisher, never()).publishPaymentFailed(any());
        verify(appointmentNotification, never()).notifyPaidCanceledAppointment(any());
    }

    @Test
    @DisplayName("When the automatic refund fails, the payment stays flagged: the clinic is notified")
    void approvedPaymentForCanceled_refundFails_keepsManualFlag() {
        doThrow(new RuntimeException("MercadoPago 500")).when(refundPort).refund(anyString(), anyString());

        receiveApprovedPayment("250.00");

        assertThat(canceled.getPaymentStatus()).isEqualTo(AppointmentPaymentStatus.PAID);
        assertThat(canceled.getPaymentId()).isEqualTo("99999");
        verify(refundPort).refund("99999", "appointment-refund-99999");
        verify(appointmentNotification).notifyPaidCanceledAppointment(canceled);
    }

    @Test
    @DisplayName("Underpaid payment for a canceled appointment is not recorded as paid; the clinic is asked to refund it")
    void underpaidPaymentForCanceled_notifiesClinicForManualRefund() {
        receiveApprovedPayment("0.01");

        assertThat(canceled.getPaymentStatus()).isEqualTo(AppointmentPaymentStatus.UNPAID);
        assertThat(canceled.getPaymentId()).isNull();
        verify(appointmentRepository, never()).save(any());
        verify(appointmentNotification, never()).notifyPaidCanceledAppointment(any());
        verify(appointmentNotification).notifyManualRefundNeeded(canceled, "99999", "valor pago abaixo do preço");
        verify(refundPort, never()).refund(anyString(), anyString());
        verify(eventPublisher, never()).publishPaymentSucceeded(any());
    }
}
