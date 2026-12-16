package com.consultafacil.domain.port.out;

public interface VideoCallPort {
    VideoCallResult createRoom(String appointmentId, long expiryEpochSeconds);
    VideoCallResult createToken(String roomName, String userId, long expiryEpochSeconds);

    record VideoCallResult(String roomUrl, String token, String expiresAt) {}
}
