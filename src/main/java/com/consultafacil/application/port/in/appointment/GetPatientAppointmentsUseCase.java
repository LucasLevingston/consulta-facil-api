package com.consultafacil.application.port.in.appointment;

import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface GetPatientAppointmentsUseCase {

    /**
     * Lists the appointments of the patient whose user id is {@code userId}.
     * Admin sees all of them; a professional sees only those booked with themselves
     * ({@code authenticatedUserId}); a patient sees only their own (any other user is denied).
     */
    Page<AppointmentResponseDTO> execute(String userId, String authenticatedUserId,
                                          boolean isAdmin, boolean isProfessional, Pageable pageable);
}
