package com.saudefacil.domain.port.out.appointment;

import com.saudefacil.domain.PatientSummary;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.enums.AppointmentSource;
import com.saudefacil.domain.enums.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// NOTE: Page/Pageable are Spring types — pragmatic compromise for pagination support.
public interface AppointmentRepositoryPort {

    Page<Appointment> findAll(Pageable pageable);

    Appointment save(Appointment appointment);

    Optional<Appointment> findById(String id);

    Page<Appointment> findByPatientId(String patientId, Pageable pageable);

    Page<Appointment> findByProfessionalId(String professionalId, Pageable pageable);

    Page<Appointment> findByProfessionalIdAndSource(String professionalId, AppointmentSource source, Pageable pageable);

    /** Appointments of one patient (profile id) that were booked with one professional (user id). */
    Page<Appointment> findByPatientIdAndProfessionalUserId(
            String patientId, String professionalUserId, Pageable pageable);

    List<Appointment> findByPatientIdAndStatus(String patientId, AppointmentStatus status);

    /**
     * True when the professional (by user id) has at least one appointment with the patient
     * (by user id) that is neither CANCELED nor a WALK_IN. Used for care-relationship authorization:
     * walk-in registrations must not grant access to the patient's profile or records.
     */
    boolean existsCareRelationshipBetweenUsers(String professionalUserId, String patientUserId);

    /**
     * True when the user, as patient or as professional, has an appointment scheduled from
     * {@code since} on, or one in any of the {@code openStatuses} whatever its date.
     */
    boolean existsOpenOrRecentForUser(String userId, LocalDateTime since, List<AppointmentStatus> openStatuses);

    List<Appointment> findByProfessionalIdAndStatusAndScheduledAtBetween(
            String professionalId, AppointmentStatus status, LocalDateTime start, LocalDateTime end);

    List<Appointment> findByProfessionalIdAndScheduledAtBetween(
            String professionalId, LocalDateTime start, LocalDateTime end);

    /** Every professional's appointments of this patient in the window (not archived). */
    List<Appointment> findByPatientIdAndScheduledAtBetween(
            String patientId, LocalDateTime start, LocalDateTime end);

    List<Appointment> findByProfessionalIdAndStatusInAndScheduledAtBetweenOrderByCheckedInAt(
            String professionalId, List<AppointmentStatus> statuses, LocalDateTime start, LocalDateTime end);

    List<Appointment> findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
            List<AppointmentStatus> statuses, LocalDateTime start, LocalDateTime end);

    List<Appointment> findClinicQueueAppointments(
            String clinicId, List<AppointmentStatus> statuses, LocalDateTime start, LocalDateTime end);

    List<Appointment> findReceptionistQueueAppointments(
            String userId, List<AppointmentStatus> statuses, LocalDateTime start, LocalDateTime end);

    Page<PatientSummary> findProfessionalPatientsByName(
            String professionalId, String search, Pageable pageable);

    Page<PatientSummary> findProfessionalPatientsByRecent(
            String professionalId, String search, Pageable pageable);


    /** Locks the professional's agenda until the current transaction ends. */
    void lockProfessionalAgenda(String professionalId);

    List<Object[]> findRatingDistributionByProfessionalId(String professionalId);

    Double findAverageRatingByProfessionalId(String professionalId);

    /** Appointment count and latest date per patient user; patients without appointments are absent. */
    List<PatientSummary> summarizeByPatientUserIds(List<String> userIds);

    /** Archived ones too, for the holder's data export. Every other read leaves them out. */
    List<Appointment> findByPatientIdIncludingArchived(String patientId);

    /** Marks the reminder as sent. Returns false when it was already claimed, possibly by another instance. */
    boolean claimReminder(String appointmentId, LocalDateTime sentAt);

    /** Gives the claim back when the reminder was not delivered, so a later pass sends it. */
    void releaseReminder(String appointmentId);

    /** Claims the WhatsApp reminder, separately from the e-mail one. Returns false when it was already claimed. */
    boolean claimWhatsappReminder(String appointmentId, LocalDateTime sentAt);

    /**
     * PENDING appointments with an online payment still open (never paid, not pay-at-clinic) that were booked
     * before {@code createdBefore} or start before {@code startedBefore}.
     */
    List<Appointment> findUnpaidOnlineAppointmentsDue(LocalDateTime createdBefore, LocalDateTime startedBefore);
}
