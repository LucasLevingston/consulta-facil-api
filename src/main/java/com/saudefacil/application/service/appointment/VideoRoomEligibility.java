package com.saudefacil.application.service.appointment;

import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.AppointmentStatus;

import java.math.BigDecimal;

/**
 * Decides whether an appointment may open a video room or receive a video token.
 * Cancelled and completed appointments never qualify. When the appointment carries a charge
 * (its own amount, or the professional's consultation price), payment must be settled.
 */
final class VideoRoomEligibility {

    private VideoRoomEligibility() {
    }

    static void requireEligible(Appointment appointment) {
        AppointmentStatus status = appointment.getStatus();
        if (status == AppointmentStatus.CANCELED || status == AppointmentStatus.COMPLETED) {
            throw new BadRequestException("Video room is not available for a canceled or completed appointment");
        }

        if (isChargeable(appointment) && !isPaid(appointment.getPaymentStatus())) {
            throw new BadRequestException("Video room is available only after the appointment is paid");
        }
    }

    private static boolean isChargeable(Appointment appointment) {
        BigDecimal amount = appointment.getPaymentAmount();
        if (amount == null && appointment.getProfessional() != null) {
            amount = appointment.getProfessional().getConsultationPrice();
        }
        return amount != null && amount.compareTo(BigDecimal.ZERO) > 0;
    }

    private static boolean isPaid(AppointmentPaymentStatus status) {
        return status == AppointmentPaymentStatus.PAID || status == AppointmentPaymentStatus.FREE;
    }
}
