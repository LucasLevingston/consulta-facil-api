package com.saudefacil.application.port.in.user;

import com.saudefacil.api.dto.user.UserResponseDTO;
import org.springframework.web.multipart.MultipartFile;

public interface UploadAvatarUseCase {
    UserResponseDTO execute(String userId, MultipartFile file);
}
