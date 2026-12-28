package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.ProfessionalProfile;

public record AppointmentBooking(
        Appointment appointment,
        ProfessionalProfile professional,
        AppointmentResponseDTO response
) {}
