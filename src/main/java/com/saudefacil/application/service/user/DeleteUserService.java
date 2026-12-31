package com.saudefacil.application.service.user;

import com.saudefacil.application.port.in.user.DeleteUserUseCase;
import com.saudefacil.application.service.subscription.SubscriptionAccountCloser;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteUserService implements DeleteUserUseCase {

    private final UserRepositoryPort userRepository;
    private final AccountCloser accountCloser;
    private final SubscriptionAccountCloser subscriptionCloser;

    @Override
    @Transactional
    @CacheEvict(value = "professional-profile", allEntries = true)
    public void execute(String id, String actorId) {
        if (id.equals(actorId)) {
            throw new BadRequestException("Administrador não pode excluir a própria conta por esta rota.");
        }
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
        if (isLastActiveAdmin(user)) {
            throw new BadRequestException("Não é possível excluir o último administrador ativo.");
        }
        // First stop the charges: if that fails, the account stays as it is.
        subscriptionCloser.close(user.getId());
        accountCloser.close(user);
        userRepository.save(user);
    }

    private boolean isLastActiveAdmin(User user) {
        return user.getRole() == UserRole.ADMIN
                && user.getDeletedAt() == null
                && userRepository.countActiveByRole(UserRole.ADMIN) <= 1;
    }
}
