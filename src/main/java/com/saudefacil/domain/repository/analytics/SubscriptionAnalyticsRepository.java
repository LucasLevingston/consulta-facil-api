package com.saudefacil.domain.repository.analytics;

import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.enums.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SubscriptionAnalyticsRepository extends JpaRepository<Subscription, String> {

    @Query("SELECT COUNT(s) FROM Subscription s WHERE s.createdAt >= :since")
    long countSince(@Param("since") LocalDateTime since);

    @Query("SELECT COUNT(s) FROM Subscription s WHERE s.status = :status AND s.createdAt >= :since")
    long countByStatusSince(@Param("status") SubscriptionStatus status, @Param("since") LocalDateTime since);

    @Query("SELECT s.status, COUNT(s) FROM Subscription s WHERE s.createdAt >= :since GROUP BY s.status")
    List<Object[]> groupByStatusSince(@Param("since") LocalDateTime since);

    @Query("SELECT s.planId, COUNT(s) FROM Subscription s WHERE s.createdAt >= :since GROUP BY s.planId")
    List<Object[]> groupByPlanSince(@Param("since") LocalDateTime since);
}
