package com.consultafacil.adapter.out.videocall;

import com.consultafacil.domain.port.out.VideoCallPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(name = "dailyco.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpVideoCallAdapter implements VideoCallPort {

    @Override
    public VideoCallResult createRoom(String appointmentId, long expiryEpochSeconds) {
        log.warn("[VideoCall] Daily.co not configured — video calls unavailable");
        return new VideoCallResult("", "", "");
    }

    @Override
    public VideoCallResult createToken(String roomName, String userId, long expiryEpochSeconds) {
        log.warn("[VideoCall] Daily.co not configured — video calls unavailable");
        return new VideoCallResult("", "", "");
    }
}
