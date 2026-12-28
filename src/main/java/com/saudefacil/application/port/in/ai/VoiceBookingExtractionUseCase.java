package com.saudefacil.application.port.in.ai;

import com.saudefacil.api.dto.ai.VoiceBookingResponseDTO;

public interface VoiceBookingExtractionUseCase {
    VoiceBookingResponseDTO execute(String transcript);
}
