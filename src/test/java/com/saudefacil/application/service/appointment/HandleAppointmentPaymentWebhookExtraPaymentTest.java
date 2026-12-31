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
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@DisplayName("HandleAppointmentPaymentWebhookService: second payments and payments still open")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class HandleAppointmentPaymentWebhookExtraPaymentTest {

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock BusinessMetrics businessMetrics;
    @Mock EventPublisher eventPublisher;
    @Mock AppointmentNotificationPort appointmentNotification;
    @Mock AppointmentPaymentRefundPort refundPort;

    @InjectMocks HandleAppointmentPaymentWebhookService service;

    Appointment appointment;

    @BeforeEach
    void setUp() {
        User pUser = User.builder().id("u-1").email("p@e.com").name("João").password("x").role(UserRole.PATIENT).build();
        PatientProfile patient = new PatientProfile(); patient.setId("pp-1"); patient.setUser(pUser);
        User dUser = User.builder().id("u-2").email("d@e.com").name("Dra.").password("x").role(UserRole.PROFESSIONAL).build();
        ProfessionalProfile prof = new ProfessionalProfile(); prof.setId("pr-1"); prof.setUser(dUser);

        appointment = new Appointment();
        appointment.setId("appt-1");
        appointment.setPatient(patient);
        appointment.setProfessional(prof);
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.setPaymentAmount(new BigDecimal("250.00"));

        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private void receive(String paymentId, String status, String amount) {
        Payment payment = mock(Payment.class);
        when(payment.getStatus()).thenReturn(status);
        when(payment.getExternalReference()).thenReturn("appointment|appt-1");
        when(payment.getTransactionAmount()).thenReturn(new BigDecimal(amount));
        try (MockedConstruction<PaymentClient> mocked = mockConstruction(PaymentClient.class,
                (client, ctx) -> when(client.get(anyLong())).thenReturn(payment))) {
            service.execute(Map.of("type", "payment", "data", Map.of("id", paymentId)));
        }
    }

    @Test
    @DisplayName("Pending, in_process and authorized payments publish nothing and count no failure")
    void openPaymentStatuses_areNotFailures() {
        for (String status : new String[] {"pending", "in_process", "authorized"}) {
            receive("33333", status, "250.00");
        }

        verify(eventPublisher, never()).publishPaymentFailed(any());
        verify(businessMetrics, never()).recordPaymentFailed();
        verify(appointmentRepository, never()).save(any());
        verify(refundPort, never()).refund(anyString(), anyString());
        verify(appointmentNotification, never()).notifyManualRefundNeeded(any(), any(), any());
    }

    @Test
    @DisplayName("A second approved payment on a PAID appointment is refunded; the first payment stays recorded")
    void secondApprovedPayment_isRefundedAndFirstPaymentKept() {
        appointment.setPaymentStatus(AppointmentPaymentStatus.PAID);
        appointment.setPaymentId("11111");

        receive("22222", "approved", "250.00");

        verify(refundPort).refund("22222", "appointment-refund-22222");
        assertThat(appointment.getPaymentId()).isEqualTo("11111");
        assertThat(appointment.getPaymentStatus()).isEqualTo(AppointmentPaymentStatus.PAID);
        verify(appointmentRepository, never()).save(any());
        verify(appointmentNotification, never()).notifyManualRefundNeeded(any(), any(), any());
        verify(eventPublisher, never()).publishPaymentSucceeded(any());
    }

    @Test
    @DisplayName("When the refund of a second approved payment fails, the clinic is notified for a manual refund")
    void secondApprovedPayment_refundFails_notifiesClinic() {
        appointment.setPaymentStatus(AppointmentPaymentStatus.PAID);
        appointment.setPaymentId("11111");
        doThrow(new RuntimeException("MercadoPago 500")).when(refundPort).refund(anyString(), anyString());

        receive("22222", "approved", "250.00");

        verify(refundPort).refund("22222", "appointment-refund-22222");
        verify(appointmentNotification).notifyManualRefundNeeded(appointment, "22222",
                "pagamento em duplicidade e estorno automático falhou");
        assertThat(appointment.getPaymentId()).isEqualTo("11111");
    }

    @Test
    @DisplayName("A redelivered webhook for the payment that paid the appointment is not refunded")
    void duplicateWebhookOfThePaidPayment_isNotRefunded() {
        appointment.setPaymentStatus(AppointmentPaymentStatus.PAID);
        appointment.setPaymentId("11111");

        receive("11111", "approved", "250.00");

        verify(refundPort, never()).refund(anyString(), anyString());
        verify(appointmentNotification, never()).notifyManualRefundNeeded(any(), any(), any());
    }

    @Test
    @DisplayName("A rejected payment is still a failure for an unpaid appointment")
    void rejectedPayment_stillPublishesFailure() {
        receive("33333", "rejected", "250.00");

        verify(businessMetrics).recordPaymentFailed();
        verify(eventPublisher).publishPaymentFailed(any());
    }
}
