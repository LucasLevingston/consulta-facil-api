package com.saudefacil.domain.port.out.appointment;

import com.saudefacil.domain.entity.Appointment;

public interface AppointmentNotificationPort {

    void notifyScheduled(Appointment appointment);

    void notifyConfirmed(Appointment appointment);

    void notifyCanceled(Appointment appointment);

    void notifyRescheduled(Appointment appointment);

    /** A payment was approved for an appointment that is already canceled: the clinic must refund it by hand. */
    void notifyPaidCanceledAppointment(Appointment appointment);

    /**
     * An approved payment the server cannot refund automatically (or chose not to) must be refunded by the clinic.
     * {@code paymentId} may be null for a payment recorded without MercadoPago; {@code reason} is shown as text.
     */
    void notifyManualRefundNeeded(Appointment appointment, String paymentId, String reason);
}
