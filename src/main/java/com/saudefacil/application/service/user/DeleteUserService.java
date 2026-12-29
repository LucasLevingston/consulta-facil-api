package com.saudefacil.application.service.user;

import com.saudefacil.application.service.subscription.SubscriptionAccountCloser;
import com.saudefacil.application.port.in.user.DeleteUserUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DeleteUserService implements DeleteUserUseCase {

    private final UserRepositoryPort userRepository;
    private final SubscriptionAccountCloser subscriptionCloser;

    @Override
    @Transactional
    public void execute(String id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
        subscriptionCloser.close(user.getId());
        anonymize(user);
        userRepository.save(user);
    }

    static void anonymize(User user) {
        user.setName("Usuário Removido");
        user.setEmail("deleted-" + user.getId() + "@removed.saudefacil.invalid");
        user.setPassword(null);
        user.setGoogleId(null);
        user.setCpf(null);
        user.setPhone(null);
        user.setBirthDate(null);
        user.setGender(null);
        user.setImageUrl(null);
        user.setImageId(null);
        user.setDeletedAt(LocalDateTime.now());
    }
}
