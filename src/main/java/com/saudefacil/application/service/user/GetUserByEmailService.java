package com.saudefacil.application.service.user;

import com.saudefacil.api.dto.user.UserResponseDTO;
import com.saudefacil.application.port.in.user.GetUserByEmailUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.util.EmailNormalizer;
import com.saudefacil.core.util.PiiMask;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class GetUserByEmailService implements GetUserByEmailUseCase {

    private final UserRepositoryPort userRepository;
    private final UserMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public UserResponseDTO execute(String email) {
        log.debug("Fetching user by email: {}", PiiMask.maskEmail(email));
        return mapper.toResponseDTO(EmailNormalizer.find(email, userRepository::findByEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User with email " + email + " not found")));
    }
}
