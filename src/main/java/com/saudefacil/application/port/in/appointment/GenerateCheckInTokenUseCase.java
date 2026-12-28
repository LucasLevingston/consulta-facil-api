package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.QrCheckInTokenDTO;

public interface GenerateCheckInTokenUseCase {

    QrCheckInTokenDTO execute(String appointmentId, String patientUserId);
}
