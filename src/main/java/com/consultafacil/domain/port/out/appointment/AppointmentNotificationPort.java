package com.consultafacil.domain.port.out.appointment;

import com.consultafacil.domain.entity.Appointment;

public interface AppointmentNotificationPort {

    void notifyScheduled(Appointment appointment);

    void notifyConfirmed(Appointment appointment);

    void notifyCanceled(Appointment appointment);

    void notifyRescheduled(Appointment appointment);
}
