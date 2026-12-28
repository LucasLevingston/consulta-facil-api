package com.consultafacil.application.service.user;

import com.consultafacil.api.dto.user.UserResponseDTO;
import com.consultafacil.application.port.in.user.UploadAvatarUseCase;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.core.exception.ServiceUnavailableException;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.port.out.StoragePort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UploadAvatarService implements UploadAvatarUseCase {

    /** Avatars are served from a public URL: only raster images (no HTML or SVG). */
    private static final Set<String> ALLOWED_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp", "image/gif", "image/avif");

    private final UserRepositoryPort userRepository;
    private final StoragePort storagePort;
    private final UserMapper mapper;

    @Override
    @Transactional
    public UserResponseDTO execute(String userId, MultipartFile file) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new BadRequestException("Envie uma imagem JPEG, PNG, WebP, GIF ou AVIF");
        }

        if (user.getImageId() != null) {
            storagePort.deletePublic(user.getImageId());
        }
        try {
            String imageUrl = storagePort.uploadPublic(file.getBytes(), file.getOriginalFilename(), contentType, "avatars");
            if (imageUrl.isBlank()) {
                throw new ServiceUnavailableException("Envio de imagem indisponível: armazenamento não configurado");
            }
            String imageId = storagePort.publicKeyOf(imageUrl);
            user.updateAvatar(imageUrl, imageId);
        } catch (IOException e) {
            throw new RuntimeException("Failed to upload avatar", e);
        }
        return mapper.toResponseDTO(userRepository.save(user));
    }
}
