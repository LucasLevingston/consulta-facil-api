package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.entity.ProfessionalProfile;

public record AppointmentBooking(
        Appointment appointment,
        ProfessionalProfile professional,
        AppointmentResponseDTO response
) {}
