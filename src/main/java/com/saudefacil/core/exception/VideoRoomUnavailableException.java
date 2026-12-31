package com.saudefacil.core.exception;

/** The video provider did not create or open the room, so the call cannot start. */
public class VideoRoomUnavailableException extends RuntimeException {
    public VideoRoomUnavailableException() {
        super("Videochamada indisponível no momento");
    }
}
