package com.saudefacil.application.service.appointment;

import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.AppointmentStatus;

/**
 * Decides whether an appointment may open a video room or receive a video token.
 * Cancelled and completed appointments never qualify. An online charge that is
 * pending or refunded also blocks it.
 */
final class VideoRoomEligibility {

    private VideoRoomEligibility() {
    }

    static void requireEligible(Appointment appointment) {
        AppointmentStatus status = appointment.getStatus();
        if (status == AppointmentStatus.CANCELED || status == AppointmentStatus.COMPLETED) {
            throw new BadRequestException("Video room is not available for a canceled or completed appointment");
        }

        // UNPAID is the default for appointments settled outside the platform, so only an
        // online charge that is still open or was refunded blocks the room.
        AppointmentPaymentStatus payment = appointment.getPaymentStatus();
        if (payment == AppointmentPaymentStatus.PENDING_PAYMENT || payment == AppointmentPaymentStatus.REFUNDED) {
            throw new BadRequestException("Video room is available only after the appointment is paid");
        }
    }
}
