package com.saudefacil.application.service.user;

import com.saudefacil.application.port.in.user.AnonymizeUserUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AnonymizeUserService implements AnonymizeUserUseCase {

    private final UserRepositoryPort userRepository;
    private final AccountAccessRevoker accessRevoker;

    @Override
    @Transactional
    public void execute(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        accessRevoker.revoke(user);
        DeleteUserService.anonymize(user);
        userRepository.save(user);
    }
}
