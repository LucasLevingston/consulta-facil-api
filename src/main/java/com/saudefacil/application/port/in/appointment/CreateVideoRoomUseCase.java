package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.VideoRoomResponseDTO;

public interface CreateVideoRoomUseCase {
    VideoRoomResponseDTO execute(String appointmentId, String userId);
}
