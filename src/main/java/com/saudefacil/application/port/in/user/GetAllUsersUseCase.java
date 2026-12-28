package com.saudefacil.application.port.in.user;

import com.saudefacil.api.dto.user.UserResponseDTO;
import com.saudefacil.domain.enums.UserRole;
import org.springframework.data.domain.Page;

public interface GetAllUsersUseCase {
    Page<UserResponseDTO> execute(int page, int size, UserRole role);
}
