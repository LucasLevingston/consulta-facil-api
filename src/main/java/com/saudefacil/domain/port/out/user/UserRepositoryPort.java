package com.saudefacil.domain.port.out.user;

import java.util.Collection;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UserRepositoryPort {

    User save(User user);

    Optional<User> findById(String id);

    Optional<User> findByEmail(String email);

    Optional<User> findByCpf(String cpf);

    Optional<User> findWalkInRecordByCpf(String cpf);

    boolean existsByEmail(String email);

    boolean existsByCpf(String cpf);

    Optional<User> findByPhone(String phone);

    List<User> findByPhoneIn(Collection<String> phones);

    Optional<User> findByGoogleId(String googleId);

    void delete(User user);

    Page<User> findAll(Pageable pageable);

    Page<User> findByRole(UserRole role, Pageable pageable);

    /** Accounts not closed at the holder's request (deletedAt is null). */
    Page<User> findActiveUsers(Pageable pageable);

    Page<User> findActiveUsersByRole(UserRole role, Pageable pageable);

    /** Active accounts whose name or e-mail contains {@code pattern} (already lower-cased, escaped, wrapped in %). */
    Page<User> searchActiveUsers(String pattern, Pageable pageable);

    Page<User> searchActiveUsersByRole(UserRole role, String pattern, Pageable pageable);

    long countActiveByRole(UserRole role);

    List<User> findByCreatedAtBeforeAndDeletedAtIsNull(LocalDateTime cutoff);
}
