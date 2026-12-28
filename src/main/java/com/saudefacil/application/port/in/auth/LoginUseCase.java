package com.saudefacil.application.port.in.auth;

import com.saudefacil.api.dto.auth.LoginRequestDTO;
import com.saudefacil.api.dto.auth.LoginResponseDTO;

public interface LoginUseCase {

    LoginResponseDTO execute(LoginRequestDTO request);
}
