package com.consultafacil.application.port.in.appointment;

import com.consultafacil.api.dto.appointment.VideoRoomResponseDTO;

public interface GetVideoRoomTokenUseCase {
    VideoRoomResponseDTO execute(String appointmentId, String userId);
}
