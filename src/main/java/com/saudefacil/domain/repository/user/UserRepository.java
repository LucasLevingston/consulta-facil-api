package com.saudefacil.domain.repository.user;

import java.util.Collection;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByEmail(String email);
    Optional<User> findByCpf(String cpf);

    Optional<User> findFirstByWalkInCpfAndPasswordIsNullAndGoogleIdIsNullOrderByCreatedAt(String walkInCpf);
    Optional<User> findByPhone(String phone);
    List<User> findByPhoneIn(Collection<String> phones);
    Optional<User> findByGoogleId(String googleId);
    boolean existsByEmail(String email);
    boolean existsByCpf(String cpf);
    Page<User> findByRole(UserRole role, Pageable pageable);
    Page<User> findByDeletedAtIsNull(Pageable pageable);
    Page<User> findByRoleAndDeletedAtIsNull(UserRole role, Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.deletedAt IS NULL AND (LOWER(u.name) LIKE :pattern ESCAPE '!' "
            + "OR LOWER(u.email) LIKE :pattern ESCAPE '!')")
    Page<User> searchActiveUsers(@Param("pattern") String pattern, Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.deletedAt IS NULL AND u.role = :role AND (LOWER(u.name) LIKE :pattern ESCAPE '!' "
            + "OR LOWER(u.email) LIKE :pattern ESCAPE '!')")
    Page<User> searchActiveUsersByRole(@Param("role") UserRole role, @Param("pattern") String pattern, Pageable pageable);
    long countByRoleAndDeletedAtIsNull(UserRole role);
    List<User> findByCreatedAtBeforeAndDeletedAtIsNull(LocalDateTime cutoff);
}
