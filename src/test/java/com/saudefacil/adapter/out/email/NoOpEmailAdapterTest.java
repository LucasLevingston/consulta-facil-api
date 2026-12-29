package com.saudefacil.adapter.out.email;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

class NoOpEmailAdapterTest {

    NoOpEmailAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new NoOpEmailAdapter();
    }

    @Test
    void isDeliveryEnabled_isFalse_soCallersDoNotReportSent() {
        assertThat(adapter.isDeliveryEnabled()).isFalse();
    }

    @Test
    void sendEmail_completesWithoutThrowing() {
        assertThatNoException().isThrownBy(() ->
                adapter.sendEmail("to@example.com", "Subject", "<p>html</p>", "text"));
    }

    @Test
    void sendPasswordReset_completesWithoutThrowing() {
        assertThatNoException().isThrownBy(() ->
                adapter.sendPasswordReset("user@example.com", "Alice", "https://app/reset?token=abc"));
    }

    @Test
    void sendAppointmentConfirmation_completesWithoutThrowing() {
        assertThatNoException().isThrownBy(() ->
                adapter.sendAppointmentConfirmation("p@example.com", "Lucas", "Dr. Silva", "10/06 14:00", "PRESENCIAL"));
    }

    @Test
    void sendAppointmentCancellation_completesWithoutThrowing() {
        assertThatNoException().isThrownBy(() ->
                adapter.sendAppointmentCancellation("p@example.com", "Lucas", "Dr. Silva", "10/06 14:00"));
    }

    @Test
    void sendAppointmentConfirmedByProfessional_completesWithoutThrowing() {
        assertThatNoException().isThrownBy(() ->
                adapter.sendAppointmentConfirmedByProfessional("p@example.com", "Lucas", "Dr. Silva", "10/06 14:00"));
    }

    @Test
    void sendAppointmentReminder_completesWithoutThrowing() {
        assertThatNoException().isThrownBy(() ->
                adapter.sendAppointmentReminder("p@example.com", "Lucas", "Dr. Silva", "10/06 14:00", "ONLINE"));
    }

    @Test
    void sendPaymentReceipt_completesWithoutThrowing() {
        assertThatNoException().isThrownBy(() ->
                adapter.sendPaymentReceipt("p@example.com", "Lucas", "appt-123", "250.00", "credit_card"));
    }

    @Test
    void sendPaymentFailure_completesWithoutThrowing() {
        assertThatNoException().isThrownBy(() ->
                adapter.sendPaymentFailure("p@example.com", "Lucas", "appt-123"));
    }

    @Test
    void sendMagicLink_completesWithoutThrowing() {
        assertThatNoException().isThrownBy(() ->
                adapter.sendMagicLink("p@example.com", "Lucas", "https://app/magic?token=xyz"));
    }

    @Test
    void sendSubscriptionExpired_completesWithoutThrowing() {
        assertThatNoException().isThrownBy(() ->
                adapter.sendSubscriptionExpired("p@example.com", "Lucas", "Pro", "https://app/billing"));
    }

    @Test
    void sendSubscriptionRenewalReminder_completesWithoutThrowing() {
        assertThatNoException().isThrownBy(() ->
                adapter.sendSubscriptionRenewalReminder("p@example.com", "Lucas", "Pro", 7, "https://app/billing"));
    }

    @Test
    void sendSubscriptionRenewed_completesWithoutThrowing() {
        assertThatNoException().isThrownBy(() ->
                adapter.sendSubscriptionRenewed("p@example.com", "Lucas", "Pro", "99.90", "2027-01-01"));
    }

    @Test
    void sendPrescriptionAvailable_completesWithoutThrowing() {
        assertThatNoException().isThrownBy(() ->
                adapter.sendPrescriptionAvailable("p@example.com", "Lucas", "https://app/download/rx-1"));
    }
}
