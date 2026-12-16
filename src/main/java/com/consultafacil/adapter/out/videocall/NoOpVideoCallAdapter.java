package com.consultafacil.adapter.out.videocall;

import com.consultafacil.domain.port.out.VideoCallPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnMissingBean(VideoCallPort.class)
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
