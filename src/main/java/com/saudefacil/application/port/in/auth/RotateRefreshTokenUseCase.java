package com.saudefacil.application.port.in.auth;

import com.saudefacil.api.dto.auth.LoginResponseDTO;

public interface RotateRefreshTokenUseCase {
    LoginResponseDTO execute(String tokenValue);
}
