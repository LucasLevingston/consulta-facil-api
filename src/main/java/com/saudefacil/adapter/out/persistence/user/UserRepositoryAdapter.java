package com.saudefacil.adapter.out.persistence.user;

import java.util.Collection;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import com.saudefacil.domain.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class UserRepositoryAdapter implements UserRepositoryPort {

    private final UserRepository userRepository;

    @Override
    public User save(User user) {
        return userRepository.save(user);
    }

    @Override
    public Optional<User> findById(String id) {
        return userRepository.findById(id);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    @Override
    public Optional<User> findByCpf(String cpf) {
        return userRepository.findByCpf(cpf);
    }

    @Override
    public Optional<User> findWalkInRecordByCpf(String cpf) {
        return userRepository.findFirstByWalkInCpfAndPasswordIsNullAndGoogleIdIsNullOrderByCreatedAt(cpf);
    }

    @Override
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    public boolean existsByCpf(String cpf) {
        return userRepository.existsByCpf(cpf);
    }

    @Override
    public Optional<User> findByPhone(String phone) {
        return userRepository.findByPhone(phone);
    }

    @Override
    public Optional<User> findByGoogleId(String googleId) {
        return userRepository.findByGoogleId(googleId);
    }

    @Override
    public void delete(User user) {
        userRepository.delete(user);
    }

    @Override
    public Page<User> findAll(Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    @Override
    public Page<User> findByRole(UserRole role, Pageable pageable) {
        return userRepository.findByRole(role, pageable);
    }

    @Override
    public Page<User> findActiveUsers(Pageable pageable) {
        return userRepository.findByDeletedAtIsNull(pageable);
    }

    @Override
    public Page<User> findActiveUsersByRole(UserRole role, Pageable pageable) {
        return userRepository.findByRoleAndDeletedAtIsNull(role, pageable);
    }

    @Override
    public Page<User> searchActiveUsers(String pattern, Pageable pageable) {
        return userRepository.searchActiveUsers(pattern, pageable);
    }

    @Override
    public Page<User> searchActiveUsersByRole(UserRole role, String pattern, Pageable pageable) {
        return userRepository.searchActiveUsersByRole(role, pattern, pageable);
    }

    @Override
    public long countActiveByRole(UserRole role) {
        return userRepository.countByRoleAndDeletedAtIsNull(role);
    }

    @Override
    public List<User> findByCreatedAtBeforeAndDeletedAtIsNull(LocalDateTime cutoff) {
        return userRepository.findByCreatedAtBeforeAndDeletedAtIsNull(cutoff);
    }

    @Override
    public List<User> findByPhoneIn(Collection<String> phones) {
        return userRepository.findByPhoneIn(phones);
    }
}
