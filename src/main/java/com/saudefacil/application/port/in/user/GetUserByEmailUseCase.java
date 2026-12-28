package com.saudefacil.application.port.in.user;

import com.saudefacil.api.dto.user.UserResponseDTO;

public interface GetUserByEmailUseCase {
    UserResponseDTO execute(String email);
}
