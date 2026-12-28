package com.saudefacil.application.port.in.user;

import com.saudefacil.api.dto.user.CreateUserDTO;
import com.saudefacil.api.dto.user.UserResponseDTO;

public interface RegisterUserUseCase {

    UserResponseDTO execute(CreateUserDTO dto);
}
