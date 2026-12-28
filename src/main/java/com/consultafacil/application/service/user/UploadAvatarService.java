package com.consultafacil.application.service.user;

import com.consultafacil.core.security.FileContentValidator;
import com.consultafacil.domain.enums.UploadFileType;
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

@Service
@RequiredArgsConstructor
public class UploadAvatarService implements UploadAvatarUseCase {

    private final UserRepositoryPort userRepository;
    private final StoragePort storagePort;
    private final UserMapper mapper;
    private final FileContentValidator fileValidator;

    @Override
    @Transactional
    public UserResponseDTO execute(String userId, MultipartFile file) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        try {
            byte[] content = file.getBytes();
            // Validated before the current avatar is deleted, so a rejected file changes nothing.
            UploadFileType type = fileValidator.requireAvatarImage(content);
            if (user.getImageId() != null) {
                storagePort.deletePublic(user.getImageId());
            }
            String imageUrl = storagePort.uploadPublic(content, type.storageName(), type.contentType(), "avatars");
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
