package com.saudefacil.application.service.user;

import com.saudefacil.core.security.FileContentValidator;
import com.saudefacil.domain.enums.UploadFileType;
import com.saudefacil.api.dto.user.UserResponseDTO;
import com.saudefacil.application.port.in.user.UploadAvatarUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.exception.ServiceUnavailableException;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.StoragePort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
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

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new RuntimeException("Failed to upload avatar", e);
        }
        // Validated first, so a rejected file changes nothing.
        UploadFileType type = fileValidator.requireAvatarImage(content);
        // The new image is stored and saved before the old one is removed. If the upload fails,
        // the user keeps a working avatar URL instead of one pointing at a deleted object.
        String imageUrl = storagePort.uploadPublic(content, type.storageName(), type.contentType(), "avatars");
        if (imageUrl.isBlank()) {
            throw new ServiceUnavailableException("Envio de imagem indisponível: armazenamento não configurado");
        }
        String oldImageId = user.getImageId();
        user.updateAvatar(imageUrl, storagePort.publicKeyOf(imageUrl));
        UserResponseDTO response = mapper.toResponseDTO(userRepository.save(user));
        if (oldImageId != null) {
            storagePort.deletePublic(oldImageId);
        }
        return response;
    }
}
