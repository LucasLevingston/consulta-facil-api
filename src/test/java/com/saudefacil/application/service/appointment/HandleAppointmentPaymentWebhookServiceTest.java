package com.saudefacil.application.service.appointment;

import com.saudefacil.core.exception.MercadoPagoLookupException;
import com.saudefacil.application.observability.BusinessMetrics;
import com.saudefacil.core.messaging.EventPublisher;
import com.saudefacil.domain.entity.*;
import com.saudefacil.domain.enums.*;
import com.saudefacil.domain.port.out.appointment.AppointmentNotificationPort;
import com.saudefacil.domain.port.out.appointment.AppointmentPaymentRefundPort;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.resources.payment.Payment;
import org.junit.jupiter.api.BeforeEach;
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
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class HandleAppointmentPaymentWebhookServiceTest {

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

        when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void execute_nonNumericPaymentId_isIgnored() {
        assertThatCode(() -> service.execute(Map.of("type", "payment", "data", Map.of("id", "abc"))))
                .doesNotThrowAnyException();
    }

    @Test
    void execute_nonPaymentType_doesNothing() {
        service.execute(Map.of("type", "preapproval"));
        verifyNoInteractions(appointmentRepository);
    }

    @Test
    void execute_missingDataField_doesNothing() {
        service.execute(Map.of("type", "payment"));
        verifyNoInteractions(appointmentRepository);
    }

    @Test
    void execute_blankPaymentId_doesNothing() {
        service.execute(Map.of("type", "payment", "data", Map.of("id", "")));
        verifyNoInteractions(appointmentRepository);
    }

    @Test
    void execute_exceptionFromPaymentClient_propagatesSoTheWebhookIsRetried() {
        assertThatThrownBy(() ->
                service.execute(Map.of("type", "payment", "data", Map.of("id", "12345"))))
                .isInstanceOf(MercadoPagoLookupException.class);
    }

    private Payment approvedPayment(String transactionAmount) {
        Payment mockPayment = mock(Payment.class);
        when(mockPayment.getStatus()).thenReturn("approved");
        when(mockPayment.getExternalReference()).thenReturn("appointment|appt-1");
        when(mockPayment.getTransactionAmount())
                .thenReturn(transactionAmount == null ? null : new BigDecimal(transactionAmount));
        return mockPayment;
    }

    private void receiveWebhookFor(Payment payment) {
        try (MockedConstruction<PaymentClient> mocked = mockConstruction(PaymentClient.class,
                (client, ctx) -> when(client.get(anyLong())).thenReturn(payment))) {
            service.execute(Map.of("type", "payment", "data", Map.of("id", "99999")));
        }
    }

    @Test
    void execute_underpaidApprovedPayment_isNotMarkedPaid() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        receiveWebhookFor(approvedPayment("0.01"));

        assertThat(appointment.getPaymentStatus()).isNotEqualTo(AppointmentPaymentStatus.PAID);
        verify(appointmentRepository, never()).save(any());
        verify(businessMetrics).recordPaymentFailed();
        verify(eventPublisher, never()).publishPaymentSucceeded(any());
        verify(appointmentNotification).notifyManualRefundNeeded(appointment, "99999", "valor pago abaixo do preço");
    }

    @Test
    void execute_approvedPaymentWithoutAmount_isNotMarkedPaid() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        receiveWebhookFor(approvedPayment(null));

        assertThat(appointment.getPaymentStatus()).isNotEqualTo(AppointmentPaymentStatus.PAID);
        verify(eventPublisher, never()).publishPaymentSucceeded(any());
    }

    @Test
    void execute_appointmentWithoutStoredPrice_isStillMarkedPaid() {
        appointment.setPaymentAmount(null);
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        receiveWebhookFor(approvedPayment("180.00"));

        assertThat(appointment.getPaymentStatus()).isEqualTo(AppointmentPaymentStatus.PAID);
    }

    @Test
    void execute_approvedPayment_marksAppointmentPaid() throws Exception {
        Payment mockPayment = approvedPayment("250.00");
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        try (MockedConstruction<PaymentClient> mocked = mockConstruction(PaymentClient.class,
                (client, ctx) -> when(client.get(anyLong())).thenReturn(mockPayment))) {

            service.execute(Map.of("type", "payment", "data", Map.of("id", "99999")));

            assertThat(appointment.getPaymentStatus()).isEqualTo(AppointmentPaymentStatus.PAID);
            verify(businessMetrics).recordPaymentSucceeded();
            verify(eventPublisher).publishPaymentSucceeded(any());
        }
    }

    @Test
    void execute_nonApprovedPayment_publishesFailed() throws Exception {
        Payment mockPayment = mock(Payment.class);
        when(mockPayment.getStatus()).thenReturn("rejected");
        when(mockPayment.getExternalReference()).thenReturn("appointment|appt-1");
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        try (MockedConstruction<PaymentClient> mocked = mockConstruction(PaymentClient.class,
                (client, ctx) -> when(client.get(anyLong())).thenReturn(mockPayment))) {

            service.execute(Map.of("type", "payment", "data", Map.of("id", "99999")));

            verify(businessMetrics).recordPaymentFailed();
            verify(eventPublisher).publishPaymentFailed(any());
        }
    }

    @Test
    void execute_rejectedPaymentAfterAppointmentPaid_isIgnoredWithoutFailedEvent() throws Exception {
        Payment mockPayment = mock(Payment.class);
        when(mockPayment.getStatus()).thenReturn("rejected");
        when(mockPayment.getExternalReference()).thenReturn("appointment|appt-1");
        appointment.setPaymentStatus(AppointmentPaymentStatus.PAID);
        appointment.setPaymentId("11111");
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        try (MockedConstruction<PaymentClient> mocked = mockConstruction(PaymentClient.class,
                (client, ctx) -> when(client.get(anyLong())).thenReturn(mockPayment))) {

            service.execute(Map.of("type", "payment", "data", Map.of("id", "99999")));

            verify(eventPublisher, never()).publishPaymentFailed(any());
            verify(businessMetrics, never()).recordPaymentFailed();
            verify(appointmentRepository, never()).save(any());
            assertThat(appointment.getPaymentStatus()).isEqualTo(AppointmentPaymentStatus.PAID);
            assertThat(appointment.getPaymentId()).isEqualTo("11111");
        }
    }

    @Test
    void execute_refNotStartingWithAppointment_doesNotProcess() throws Exception {
        Payment mockPayment = mock(Payment.class);
        when(mockPayment.getStatus()).thenReturn("approved");
        when(mockPayment.getExternalReference()).thenReturn("subscription|user-1");

        try (MockedConstruction<PaymentClient> mocked = mockConstruction(PaymentClient.class,
                (client, ctx) -> when(client.get(anyLong())).thenReturn(mockPayment))) {

            service.execute(Map.of("type", "payment", "data", Map.of("id", "99999")));

            verifyNoInteractions(appointmentRepository);
        }
    }

    @Test
    void execute_nullExternalRef_doesNotProcess() throws Exception {
        Payment mockPayment = mock(Payment.class);
        when(mockPayment.getStatus()).thenReturn("approved");
        when(mockPayment.getExternalReference()).thenReturn(null);

        try (MockedConstruction<PaymentClient> mocked = mockConstruction(PaymentClient.class,
                (client, ctx) -> when(client.get(anyLong())).thenReturn(mockPayment))) {

            service.execute(Map.of("type", "payment", "data", Map.of("id", "99999")));

            verifyNoInteractions(appointmentRepository);
        }
    }

    @Test
    void execute_failureWhileSaving_propagatesSoTheWebhookIsRetried() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any())).thenThrow(new IllegalStateException("database down"));
        Payment payment = approvedPayment("250.00");

        assertThatThrownBy(() -> receiveWebhookFor(payment)).isInstanceOf(IllegalStateException.class);
    }

    private Payment reversedPayment(String status) {
        Payment payment = mock(Payment.class);
        when(payment.getStatus()).thenReturn(status);
        when(payment.getExternalReference()).thenReturn("appointment|appt-1");
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        appointment.setPaymentStatus(AppointmentPaymentStatus.PAID);
        return payment;
    }

    @Test
    void execute_refundOrChargebackOfThePaidPayment_marksRefunded() {
        for (String status : new String[] {"refunded", "charged_back"}) {
            Payment payment = reversedPayment(status);
            appointment.setPaymentId("99999");

            receiveWebhookFor(payment);

            assertThat(appointment.getPaymentStatus()).isEqualTo(AppointmentPaymentStatus.REFUNDED);
        }
        verify(eventPublisher, never()).publishPaymentFailed(any());
    }

    @Test
    void execute_refundOfAnotherPayment_keepsThePaidAppointment() {
        Payment payment = reversedPayment("refunded");
        appointment.setPaymentId("11111");

        receiveWebhookFor(payment);

        assertThat(appointment.getPaymentStatus()).isEqualTo(AppointmentPaymentStatus.PAID);
    }
}
