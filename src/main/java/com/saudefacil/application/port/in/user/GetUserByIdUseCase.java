package com.saudefacil.application.port.in.user;

import com.saudefacil.api.dto.user.UserResponseDTO;

public interface GetUserByIdUseCase {
    UserResponseDTO execute(String id);
}
