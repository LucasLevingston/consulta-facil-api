package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.PaymentResponseDTO;

import java.math.BigDecimal;

public interface CreateAppointmentPaymentUseCase {

    PaymentResponseDTO execute(String appointmentId, String patientUserId, BigDecimal amount);
}
