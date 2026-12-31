package com.saudefacil.domain.repository.analytics;

import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/** Every count here leaves out soft-deleted accounts (deletedAt set by the account closure). */
public interface UserAnalyticsRepository extends JpaRepository<User, String> {

    @Query("SELECT COUNT(u) FROM User u WHERE u.deletedAt IS NULL")
    long countActive();

    long countByRoleAndDeletedAtIsNull(UserRole role);

    @Query("SELECT COUNT(u) FROM User u WHERE u.createdAt >= :since AND u.deletedAt IS NULL")
    long countNewSince(@Param("since") LocalDateTime since);

    @Query("SELECT YEAR(u.createdAt), MONTH(u.createdAt), COUNT(u) FROM User u " +
           "WHERE u.createdAt >= :since AND u.deletedAt IS NULL " +
           "GROUP BY YEAR(u.createdAt), MONTH(u.createdAt) " +
           "ORDER BY YEAR(u.createdAt), MONTH(u.createdAt)")
    List<Object[]> growthByMonth(@Param("since") LocalDateTime since);

    @Query("SELECT u.role, COUNT(u) FROM User u WHERE u.deletedAt IS NULL GROUP BY u.role")
    List<Object[]> groupByRole();
}
