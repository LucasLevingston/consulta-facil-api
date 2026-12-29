package com.saudefacil.application.port.in.prescription;

import com.saudefacil.api.dto.prescription.PrescriptionDTO;

import java.util.List;

public interface ListAppointmentPrescriptionsUseCase {
    List<PrescriptionDTO> execute(String userId, String appointmentId);
}
