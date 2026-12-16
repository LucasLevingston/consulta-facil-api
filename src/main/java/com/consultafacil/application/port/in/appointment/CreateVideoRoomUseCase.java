package com.consultafacil.application.port.in.appointment;

import com.consultafacil.api.dto.appointment.VideoRoomResponseDTO;

public interface CreateVideoRoomUseCase {
    VideoRoomResponseDTO execute(String appointmentId, String userId);
}
