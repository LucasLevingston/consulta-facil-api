package com.saudefacil.domain.port.out.appointment;

import com.saudefacil.domain.entity.Appointment;

public interface AppointmentNotificationPort {

    void notifyScheduled(Appointment appointment);

    void notifyConfirmed(Appointment appointment);

    void notifyCanceled(Appointment appointment);

    void notifyRescheduled(Appointment appointment);

    /** A payment was approved for an appointment that is already canceled: the clinic must refund it by hand. */
    void notifyPaidCanceledAppointment(Appointment appointment);
}
