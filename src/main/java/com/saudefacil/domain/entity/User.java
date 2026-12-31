package com.saudefacil.domain.entity;

import com.saudefacil.domain.enums.Gender;
import com.saudefacil.domain.enums.UserRole;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_email", columnList = "email", unique = true),
        @Index(name = "idx_cpf", columnList = "cpf")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    private String password;

    @Column(name = "google_id", unique = true)
    private String googleId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private UserRole role = UserRole.PATIENT;

    private String phone;

    @Builder.Default
    @Column(name = "whatsapp_notifications_enabled", nullable = false)
    private boolean whatsappNotificationsEnabled = true;

    @Builder.Default
    @Column(name = "email_notifications_enabled", nullable = false)
    private boolean emailNotificationsEnabled = true;

    /** Set when the account was anonymized at the holder's request (LGPD art. 18, VI). */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "last_data_export_at")
    private LocalDateTime lastDataExportAt;

    @Column(name = "consent_given_at")
    private LocalDateTime consentGivenAt;

    @Column(name = "consent_version", length = 10)
    private String consentVersion;

    @Column(unique = true)
    private String cpf;

    /** CPF typed by the staff on a walk-in record. It does not reserve the CPF for login or registration. */
    @Column(name = "walk_in_cpf", length = 14)
    private String walkInCpf;

    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    private String imageUrl;

    private String imageId;

    @Builder.Default
    private int failedLoginAttempts = 0;

    private LocalDateTime lockedUntil;

    /** Access tokens issued at or before this instant are rejected. Set when the password is reset. */
    @Column(name = "tokens_valid_after")
    private LocalDateTime tokensValidAfter;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    private Address address;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    private PatientProfile patientProfile;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    private ProfessionalProfile professionalProfile;

    @OneToMany(mappedBy = "guardian", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @ToString.Exclude
    private List<Dependent> dependents = new ArrayList<>();

    // --- Domain behaviour methods ---

    public void recordFailedLogin(int maxAttempts, int lockoutMinutes) {
        // A lock that already ended starts a new count: one wrong password must not lock the account again.
        if (this.lockedUntil != null && !isCurrentlyLocked()) {
            resetLoginAttempts();
        }
        this.failedLoginAttempts++;
        if (this.failedLoginAttempts >= maxAttempts) {
            this.lockedUntil = LocalDateTime.now().plusMinutes(lockoutMinutes);
        }
    }

    public void resetLoginAttempts() {
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
    }

    /**
     * True when an access token with this issue time was minted at or before the last revocation point.
     * Compared at whole-second precision, the precision of the JWT iat claim; a missing iat counts as revoked.
     */
    public boolean revokesTokenIssuedAt(Date issuedAt) {
        if (this.tokensValidAfter == null) {
            return false;
        }
        if (issuedAt == null) {
            return true;
        }
        long cutoff = this.tokensValidAfter.atZone(ZoneId.systemDefault()).toEpochSecond();
        return issuedAt.toInstant().getEpochSecond() <= cutoff;
    }

    public boolean isCurrentlyLocked() {
        return this.lockedUntil != null && this.lockedUntil.isAfter(LocalDateTime.now());
    }

    /** A record the staff created at the desk: nobody can sign in to it. */
    public boolean isWalkInRecord() {
        boolean createdByStaff = walkInCpf != null
                || (email != null && email.startsWith("walkin-") && email.endsWith(".local"));
        return createdByStaff && password == null && googleId == null;
    }

    /**
     * True only when the CPF and birth date presented by the person equal the ones stored on this account.
     * A missing value on either side never matches, so an account without both identifiers cannot be proven.
     */
    public boolean presentsIdentity(String presentedCpf, LocalDate presentedBirthDate) {
        String storedDigits = digitsOf(this.cpf);
        String presentedDigits = digitsOf(presentedCpf);
        return storedDigits != null && !storedDigits.isEmpty()
                && storedDigits.equals(presentedDigits)
                && this.birthDate != null
                && this.birthDate.equals(presentedBirthDate);
    }

    /** True only when the CPF typed at the desk equals the one stored on this walk-in record. */
    public boolean hasWalkInCpf(String presentedCpf) {
        String storedDigits = digitsOf(this.walkInCpf);
        return storedDigits != null && !storedDigits.isEmpty()
                && storedDigits.equals(digitsOf(presentedCpf));
    }

    private static String digitsOf(String value) {
        return value == null ? null : value.replaceAll("\\D", "");
    }

    public void promote(UserRole newRole) {
        this.role = newRole;
    }

    public void updateAvatar(String imageUrl, String imageId) {
        this.imageUrl = imageUrl;
        this.imageId = imageId;
    }

    public void clearAvatar() {
        this.imageUrl = null;
        this.imageId = null;
    }
}
