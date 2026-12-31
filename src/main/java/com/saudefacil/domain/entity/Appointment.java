package com.saudefacil.domain.entity;

import com.saudefacil.domain.enums.AppointmentModality;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.AppointmentSource;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.PaymentMethod;
import com.saudefacil.domain.enums.WalkInPaymentMethod;
import com.saudefacil.domain.exception.InvalidStateException;
import java.math.BigDecimal;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "appointments", indexes = {
    @Index(name = "idx_patient_id", columnList = "patient_id"),
    @Index(name = "idx_professional_id", columnList = "professional_id"),
    @Index(name = "idx_scheduled_at", columnList = "scheduled_at"),
    @Index(name = "idx_status", columnList = "status")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Appointment {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    private String id;

    @ManyToOne
    @JoinColumn(name = "patient_id", nullable = false)
    @ToString.Exclude
    private PatientProfile patient;

    @ManyToOne
    @JoinColumn(name = "professional_id", nullable = false)
    @ToString.Exclude
    private ProfessionalProfile professional;

    @Column(nullable = false)
    private LocalDateTime scheduledAt;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private AppointmentModality modality = AppointmentModality.IN_PERSON;

    @Column(length = 255)
    private String meetLink;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private AppointmentStatus status = AppointmentStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String cancellationReason;

    @Column
    private LocalDateTime previousScheduledAt;

    /** User who confirmed the identity document before a walk-in was linked to an account. */
    @Column(name = "identity_verified_by", length = 36)
    private String identityVerifiedBy;

    /** When the identity was matched on the server (CPF and birth date) before the walk-in was linked. */
    @Column(name = "identity_verified_at")
    private LocalDateTime identityVerifiedAt;

    @Column
    private LocalDateTime checkedInAt;

    /** When the day-before e-mail reminder was claimed; set once, so replicas send it only once. */
    @Column(name = "reminder_sent_at")
    private LocalDateTime reminderSentAt;

    /** When the day-before WhatsApp reminder was claimed. Its own claim, so an undelivered e-mail does not hold it back. */
    @Column(name = "whatsapp_reminder_sent_at")
    private LocalDateTime whatsappReminderSentAt;

    @Column
    private LocalDateTime calledAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private AppointmentPaymentStatus paymentStatus = AppointmentPaymentStatus.UNPAID;

    @Column(precision = 10, scale = 2)
    private BigDecimal paymentAmount;

    @ManyToOne
    @JoinColumn(name = "service_id")
    @ToString.Exclude
    private ProfessionalService service;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    private PaymentMethod chosenPaymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    @Builder.Default
    private AppointmentSource source = AppointmentSource.ONLINE;

    @Enumerated(EnumType.STRING)
    @Column(name = "walk_in_payment_method", length = 30)
    private WalkInPaymentMethod walkInPaymentMethod;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(length = 255)
    private String paymentPreferenceId;

    @Column(length = 255)
    private String paymentId;

    @Column
    private Integer rating;

    @Column(columnDefinition = "TEXT")
    private String ratingComment;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private long version;

    /** Set when removed from the screens; the row and its clinical records are kept (Lei 13.787/2018). */
    @Column(name = "archived_at")
    private LocalDateTime archivedAt;

    // --- Factory method ---

    public static Appointment schedule(PatientProfile patient, ProfessionalProfile professional,
                                       LocalDateTime scheduledAt, String reason, String notes,
                                       AppointmentModality modality, ProfessionalService service,
                                       BigDecimal paymentAmount, PaymentMethod paymentMethod) {
        return Appointment.builder()
                .patient(patient)
                .professional(professional)
                .scheduledAt(scheduledAt)
                .reason(reason)
                .notes(notes)
                .modality(modality != null ? modality : AppointmentModality.IN_PERSON)
                .status(AppointmentStatus.PENDING)
                .service(service)
                .paymentAmount(paymentAmount)
                .chosenPaymentMethod(paymentMethod)
                .build();
    }

    // --- Domain behaviour methods ---

    public void archive(LocalDateTime now) {
        this.archivedAt = now;
    }

    public boolean isArchived() {
        return archivedAt != null;
    }

    public void confirm() {
        if (this.status != AppointmentStatus.PENDING) {
            throw new InvalidStateException(
                    "Only PENDING appointments can be confirmed. Current: " + status);
        }
        this.status = AppointmentStatus.CONFIRMED;
    }

    public void cancel(String reason) {
        if (this.status == AppointmentStatus.COMPLETED
                || this.status == AppointmentStatus.CANCELED) {
            throw new InvalidStateException(
                    "Cannot cancel appointment with status: " + status);
        }
        this.status = AppointmentStatus.CANCELED;
        this.cancellationReason = reason;
    }

    public void complete() {
        if (this.status != AppointmentStatus.CONFIRMED
                && this.status != AppointmentStatus.IN_PROGRESS) {
            throw new InvalidStateException(
                    "Only CONFIRMED or IN_PROGRESS appointments can be completed. Current: " + status);
        }
        this.status = AppointmentStatus.COMPLETED;
    }

    public void checkIn(LocalDateTime now) {
        if (this.status != AppointmentStatus.CONFIRMED
                && this.status != AppointmentStatus.PENDING) {
            throw new InvalidStateException(
                    "Appointment is not in a check-in eligible status. Current: " + status);
        }
        this.status = AppointmentStatus.CHECKED_IN;
        this.checkedInAt = now;
    }

    public void callNext(LocalDateTime now) {
        if (this.status != AppointmentStatus.CHECKED_IN) {
            throw new InvalidStateException(
                    "Patient has not checked in yet. Current: " + status);
        }
        this.status = AppointmentStatus.IN_PROGRESS;
        this.calledAt = now;
    }

    public void reschedule(LocalDateTime newScheduledAt, String newReason) {
        if (this.status != AppointmentStatus.PENDING
                && this.status != AppointmentStatus.CONFIRMED) {
            throw new InvalidStateException(
                    "Only PENDING or CONFIRMED appointments can be rescheduled. Current: " + status);
        }
        if (!Objects.equals(this.scheduledAt, newScheduledAt)) {
            // The day-before reminders were for the old time: a moved appointment must be reminded again.
            this.reminderSentAt = null;
            this.whatsappReminderSentAt = null;
        }
        this.previousScheduledAt = this.scheduledAt;
        this.scheduledAt = newScheduledAt;
        if (newReason != null) {
            this.reason = newReason;
        }
    }

    public void rate(int stars, String comment) {
        if (this.status != AppointmentStatus.COMPLETED) {
            throw new InvalidStateException("Only COMPLETED appointments can be rated");
        }
        if (this.rating != null) {
            throw new InvalidStateException("Appointment has already been rated");
        }
        this.rating = stars;
        this.ratingComment = comment;
    }
}
