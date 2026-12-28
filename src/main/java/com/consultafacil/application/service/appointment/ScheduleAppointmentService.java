package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import com.consultafacil.application.port.in.appointment.ScheduleAppointmentUseCase;
import com.consultafacil.application.port.in.command.ScheduleAppointmentCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Deliberately not transactional: the appointment is committed by {@link AppointmentBookingService}
 * before the checkout is requested, so a payment gateway failure cannot roll the booking back.
 */
@Service
@RequiredArgsConstructor
public class ScheduleAppointmentService implements ScheduleAppointmentUseCase {

    private final AppointmentBookingService bookingService;
    private final AppointmentCheckoutInitiator checkoutInitiator;

    @Override
    public AppointmentResponseDTO execute(ScheduleAppointmentCommand command) {
        AppointmentBooking booking = bookingService.book(command);
        AppointmentResponseDTO response = booking.response();
        checkoutInitiator.maybeInitiateCheckout(
                booking.appointment(), booking.professional(), command.userId(),
                booking.appointment().getPaymentAmount(), booking.appointment().getChosenPaymentMethod(),
                response);
        response.setPaymentTiming(booking.professional().getPaymentTiming());
        return response;
    }
}
