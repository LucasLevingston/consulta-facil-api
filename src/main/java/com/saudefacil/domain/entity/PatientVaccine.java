package com.saudefacil.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "patient_vaccines")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class PatientVaccine {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_profile_id", nullable = false)
    @ToString.Exclude
    private PatientProfile patientProfile;

    @Column(name = "vaccine_name", nullable = false)
    private String vaccineName;

    @Column(name = "dose_number")
    private String doseNumber;

    @Column(name = "administered_at")
    private LocalDate administeredAt;

    @Column(length = 500)
    private String notes;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Set when the holder removes it from the screens; the row is kept (Lei 13.787/2018). */
    @Column(name = "archived_at")
    private LocalDateTime archivedAt;

    public void archive(LocalDateTime now) {
        this.archivedAt = now;
    }

    public boolean isArchived() {
        return archivedAt != null;
    }
}
