package com.saudefacil.domain.repository.analytics;

import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentAnalyticsRepository extends JpaRepository<Appointment, String> {

    long countByStatusAndArchivedAtIsNull(AppointmentStatus status);

    @Query("SELECT YEAR(a.scheduledAt), MONTH(a.scheduledAt), COUNT(a) FROM Appointment a " +
           "WHERE a.scheduledAt >= :since AND a.archivedAt IS NULL " +
           "GROUP BY YEAR(a.scheduledAt), MONTH(a.scheduledAt) " +
           "ORDER BY YEAR(a.scheduledAt), MONTH(a.scheduledAt)")
    List<Object[]> countByMonth(@Param("since") LocalDateTime since);

    @Query("SELECT a.status, COUNT(a) FROM Appointment a WHERE a.archivedAt IS NULL GROUP BY a.status")
    List<Object[]> groupByStatus();

    @Query("SELECT a.modality, COUNT(a) FROM Appointment a WHERE a.archivedAt IS NULL GROUP BY a.modality")
    List<Object[]> groupByModality();
}
