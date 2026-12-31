package com.saudefacil.domain.repository.appointment;

import com.saudefacil.domain.PatientSummary;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.AppointmentSource;
import com.saudefacil.domain.enums.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, String> {

    // Eager-load patient.user + professional.user + service to eliminate N+1 on list endpoints
    @EntityGraph(attributePaths = {"patient.user", "professional.user", "service"})
    @Override
    Page<Appointment> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"patient.user", "professional.user", "service"})
    Page<Appointment> findByArchivedAtIsNull(Pageable pageable);

    @EntityGraph(attributePaths = {"patient.user", "professional.user", "service"})
    Page<Appointment> findByPatientId(String patientId, Pageable pageable);

    @EntityGraph(attributePaths = {"patient.user", "professional.user", "service"})
    Page<Appointment> findByPatientIdAndArchivedAtIsNull(String patientId, Pageable pageable);

    @EntityGraph(attributePaths = {"patient.user", "professional.user", "service"})
    Page<Appointment> findByProfessionalIdAndArchivedAtIsNull(String professionalId, Pageable pageable);

    @EntityGraph(attributePaths = {"patient.user", "professional.user", "service"})
    Page<Appointment> findByProfessionalIdAndSourceAndArchivedAtIsNull(String professionalId, AppointmentSource source, Pageable pageable);

    @EntityGraph(attributePaths = {"patient.user", "professional.user", "service"})
    Optional<Appointment> findById(String id);

    List<Appointment> findByPatientIdAndStatusAndArchivedAtIsNull(String patientId, AppointmentStatus status);

    // Walk-ins are excluded: registering one must not grant the professional access to the patient.
    // Rows with a null source (legacy) are kept.
    @Query("""
            SELECT COUNT(a) FROM Appointment a
            WHERE a.professional.user.id = :professionalUserId
            AND a.patient.user.id = :patientUserId
            AND a.status <> :excludedStatus
            AND a.archivedAt IS NULL
            AND (a.source IS NULL OR a.source <> :walkIn)
            """)
    long countNonCancelledBetweenUsers(
            @Param("professionalUserId") String professionalUserId,
            @Param("patientUserId") String patientUserId,
            @Param("excludedStatus") AppointmentStatus excludedStatus,
            @Param("walkIn") AppointmentSource walkIn);

    @EntityGraph(attributePaths = {"patient.user", "professional.user", "service"})
    @Query(value = """
            SELECT a FROM Appointment a
            WHERE a.patient.id = :patientId
            AND a.professional.user.id = :professionalUserId
            AND a.archivedAt IS NULL
            """,
            countQuery = """
            SELECT COUNT(a) FROM Appointment a
            WHERE a.patient.id = :patientId
            AND a.professional.user.id = :professionalUserId
            AND a.archivedAt IS NULL
            """)
    Page<Appointment> findByPatientIdAndProfessionalUserId(
            @Param("patientId") String patientId,
            @Param("professionalUserId") String professionalUserId,
            Pageable pageable);

    List<Appointment> findByProfessionalIdAndStatusAndScheduledAtBetweenAndArchivedAtIsNull(
            String professionalId, AppointmentStatus status, LocalDateTime start, LocalDateTime end);
    @EntityGraph(attributePaths = {"service"})
    List<Appointment> findByProfessionalIdAndScheduledAtBetweenAndArchivedAtIsNull(
            String professionalId, LocalDateTime start, LocalDateTime end);

    @EntityGraph(attributePaths = {"service"})
    List<Appointment> findByPatientIdAndScheduledAtBetweenAndArchivedAtIsNull(
            String patientId, LocalDateTime start, LocalDateTime end);
    /** Row lock (SELECT ... FOR UPDATE) that serialises bookings of one professional until commit. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM ProfessionalProfile p WHERE p.id = :professionalId")
    Optional<ProfessionalProfile> lockProfessionalAgenda(@Param("professionalId") String professionalId);

    @EntityGraph(attributePaths = {"patient.user", "professional.user"})
    List<Appointment> findByProfessionalIdAndStatusInAndScheduledAtBetweenAndArchivedAtIsNullOrderByCheckedInAt(
            String professionalId, List<AppointmentStatus> statuses, LocalDateTime start, LocalDateTime end);

    @EntityGraph(attributePaths = {"patient.user", "professional.user"})
    List<Appointment> findByStatusInAndScheduledAtBetweenAndArchivedAtIsNullOrderByCheckedInAt(
            List<AppointmentStatus> statuses, LocalDateTime start, LocalDateTime end);

    /** Online charges still open: a payment preference exists and nothing was paid, and the window has passed. */
    @EntityGraph(attributePaths = {"patient.user", "professional.user"})
    @Query("""
            SELECT a FROM Appointment a
            WHERE a.status = :status
              AND a.paymentStatus = :paymentStatus
              AND a.paymentPreferenceId IS NOT NULL
              AND a.archivedAt IS NULL
              AND (a.createdAt < :createdBefore OR a.scheduledAt < :startedBefore)
            """)
    List<Appointment> findOnlinePaymentOpenDue(
            @Param("status") AppointmentStatus status,
            @Param("paymentStatus") AppointmentPaymentStatus paymentStatus,
            @Param("createdBefore") LocalDateTime createdBefore,
            @Param("startedBefore") LocalDateTime startedBefore);

    @Query("""
            SELECT a FROM Appointment a
            JOIN FETCH a.professional p
            JOIN FETCH p.user
            JOIN p.clinicMemberships m
            WHERE m.clinic.id = :clinicId
            AND a.status IN :statuses
            AND a.archivedAt IS NULL
            AND a.scheduledAt BETWEEN :start AND :end
            ORDER BY a.checkedInAt ASC NULLS LAST
            """)
    List<Appointment> findClinicQueueAppointments(
            @Param("clinicId") String clinicId,
            @Param("statuses") List<AppointmentStatus> statuses,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    /** Queue of every clinic the receptionist (user id) is registered at; nothing from other clinics. */
    @Query("""
            SELECT DISTINCT a FROM Appointment a
            JOIN FETCH a.professional p
            JOIN FETCH p.user
            JOIN p.clinicMemberships m
            WHERE m.clinic.id IN (SELECT r.clinic.id FROM ClinicReceptionist r WHERE r.user.id = :userId)
            AND a.status IN :statuses
            AND a.archivedAt IS NULL
            AND a.scheduledAt BETWEEN :start AND :end
            ORDER BY a.checkedInAt ASC NULLS LAST
            """)
    List<Appointment> findReceptionistQueueAppointments(
            @Param("userId") String userId,
            @Param("statuses") List<AppointmentStatus> statuses,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query(value = """
            SELECT new com.saudefacil.domain.PatientSummary(
                u.id, u.name, MAX(a.scheduledAt), COUNT(a.id))
            FROM Appointment a
            JOIN a.patient p
            JOIN p.user u
            WHERE a.professional.id = :professionalId
            AND (:search = '' OR LOWER(u.name) LIKE LOWER(CONCAT('%', :search, '%')))
            AND a.archivedAt IS NULL
            GROUP BY u.id, u.name
            ORDER BY u.name ASC
            """,
            countQuery = """
            SELECT COUNT(DISTINCT p.id)
            FROM Appointment a JOIN a.patient p JOIN p.user u
            WHERE a.professional.id = :professionalId
            AND (:search = '' OR LOWER(u.name) LIKE LOWER(CONCAT('%', :search, '%')))
            AND a.archivedAt IS NULL
            """)
    Page<PatientSummary> findProfessionalPatientsByName(
            @Param("professionalId") String professionalId,
            @Param("search") String search,
            Pageable pageable);

    @Query(value = """
            SELECT new com.saudefacil.domain.PatientSummary(
                u.id, u.name, MAX(a.scheduledAt), COUNT(a.id))
            FROM Appointment a
            JOIN a.patient p
            JOIN p.user u
            WHERE a.professional.id = :professionalId
            AND (:search = '' OR LOWER(u.name) LIKE LOWER(CONCAT('%', :search, '%')))
            AND a.archivedAt IS NULL
            GROUP BY u.id, u.name
            ORDER BY MAX(a.scheduledAt) DESC
            """,
            countQuery = """
            SELECT COUNT(DISTINCT p.id)
            FROM Appointment a JOIN a.patient p JOIN p.user u
            WHERE a.professional.id = :professionalId
            AND (:search = '' OR LOWER(u.name) LIKE LOWER(CONCAT('%', :search, '%')))
            AND a.archivedAt IS NULL
            """)
    Page<PatientSummary> findProfessionalPatientsByRecent(
            @Param("professionalId") String professionalId,
            @Param("search") String search,
            Pageable pageable);

    @Query("SELECT a.rating, COUNT(a) FROM Appointment a " +
           "WHERE a.professional.id = :professionalId AND a.rating IS NOT NULL AND a.archivedAt IS NULL " +
           "GROUP BY a.rating ORDER BY a.rating")
    List<Object[]> findRatingDistributionByProfessionalId(@Param("professionalId") String professionalId);

    @Query("SELECT AVG(a.rating) FROM Appointment a " +
           "WHERE a.professional.id = :professionalId AND a.rating IS NOT NULL AND a.archivedAt IS NULL")
    Double findAverageRatingByProfessionalId(@Param("professionalId") String professionalId);

    @Query("""
            SELECT new com.saudefacil.domain.PatientSummary(
                u.id, u.name, MAX(a.scheduledAt), COUNT(a.id))
            FROM Appointment a
            JOIN a.patient p
            JOIN p.user u
            WHERE u.id IN :userIds
            AND a.archivedAt IS NULL
            GROUP BY u.id, u.name
            """)
    List<PatientSummary> summarizeByPatientUserIds(@Param("userIds") List<String> userIds);

    @Modifying
    @Query("UPDATE Appointment a SET a.reminderSentAt = :sentAt WHERE a.id = :id AND a.reminderSentAt IS NULL")
    int markReminderSentIfUnsent(@Param("id") String id, @Param("sentAt") LocalDateTime sentAt);

    @Modifying
    @Query("UPDATE Appointment a SET a.reminderSentAt = NULL WHERE a.id = :id")
    int clearReminderSent(@Param("id") String id);

    @Modifying
    @Query("UPDATE Appointment a SET a.whatsappReminderSentAt = :sentAt WHERE a.id = :id AND a.whatsappReminderSentAt IS NULL")
    int markWhatsappReminderSentIfUnsent(@Param("id") String id, @Param("sentAt") LocalDateTime sentAt);

    @Query("SELECT COUNT(a) > 0 FROM Appointment a "
            + "WHERE (a.patient.user.id = :userId OR a.professional.user.id = :userId) "
            + "AND (a.scheduledAt >= :since OR a.status IN :openStatuses)")
    boolean existsOpenOrRecentForUser(@Param("userId") String userId,
                                      @Param("since") LocalDateTime since,
                                      @Param("openStatuses") List<AppointmentStatus> openStatuses);
}
