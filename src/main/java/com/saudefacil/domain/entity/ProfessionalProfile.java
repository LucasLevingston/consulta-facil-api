package com.saudefacil.domain.entity;

import com.saudefacil.domain.enums.CouncilType;
import com.saudefacil.domain.enums.PaymentMethod;
import com.saudefacil.domain.enums.PaymentTiming;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.ProfessionalType;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.exception.InvalidStateException;
import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import lombok.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "professional_profiles", indexes = {
    @Index(name = "idx_specialty", columnList = "specialty")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class ProfessionalProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    private String id;

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    @ToString.Exclude
    private User user;

    @Enumerated(EnumType.STRING)
    private ProfessionalType profession;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Specialty specialty;

    @Column(nullable = false, unique = true)
    private String licenseNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ProfessionalProfileStatus status = ProfessionalProfileStatus.PENDING_REVIEW;

    private String city;
    private String state;
    private String address;

    private Double latitude;

    private Double longitude;

    @Column(precision = 10, scale = 2)
    private BigDecimal consultationPrice;

    @ElementCollection(targetClass = PaymentMethod.class, fetch = FetchType.LAZY)
    @CollectionTable(name = "professional_payment_methods", joinColumns = @JoinColumn(name = "professional_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method")
    @BatchSize(size = 20)
    @Builder.Default
    private Set<PaymentMethod> acceptedPaymentMethods = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private PaymentTiming paymentTiming = PaymentTiming.AT_CONSULTATION;

    @OneToMany(mappedBy = "professional", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 20)
    @Builder.Default
    @ToString.Exclude
    private List<Appointment> appointments = new ArrayList<>();

    @OneToMany(mappedBy = "professionalProfile", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 20)
    @Builder.Default
    @ToString.Exclude
    private List<ClinicMember> clinicMemberships = new ArrayList<>();

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(name = "instagram_url")
    private String instagramUrl;

    @Column(name = "linkedin_url")
    private String linkedinUrl;

    @Column(name = "website_url")
    private String websiteUrl;

    @Column(name = "facebook_url")
    private String facebookUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "council_type")
    private CouncilType councilType;

    @Column(name = "council_state", length = 2)
    private String councilState;

    @Column(name = "zip_code")
    private String zipCode;

    @Column(name = "neighborhood")
    private String neighborhood;

    @Column(name = "street_number")
    private String streetNumber;

    @Column(name = "complement")
    private String complement;

    @OneToMany(mappedBy = "professionalProfile", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 20)
    @Builder.Default
    @ToString.Exclude
    private List<ProfessionalEducation> education = new ArrayList<>();

    @OneToMany(mappedBy = "professionalProfile", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 20)
    @Builder.Default
    @ToString.Exclude
    private List<ProfessionalExperience> experience = new ArrayList<>();

    @OneToMany(mappedBy = "professionalProfile", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 20)
    @Builder.Default
    @ToString.Exclude
    private List<ProfessionalCertificate> certificates = new ArrayList<>();


    // --- Domain behaviour methods ---

    public void approve() {
        if (this.status != ProfessionalProfileStatus.PENDING_REVIEW) {
            throw new InvalidStateException(
                    "Application is not pending review. Current: " + status);
        }
        this.status = ProfessionalProfileStatus.ACTIVE;
    }

    public void reject() {
        if (this.status != ProfessionalProfileStatus.PENDING_REVIEW) {
            throw new InvalidStateException(
                    "Application is not pending review. Current: " + status);
        }
        this.status = ProfessionalProfileStatus.REJECTED;
    }

    /** A rejected applicant applies again: the new data replaces the old and the application is reviewed again. */
    public void resubmit(ProfessionalType newProfession, Specialty newSpecialty, String newLicenseNumber) {
        if (this.status != ProfessionalProfileStatus.REJECTED) {
            throw new InvalidStateException(
                    "Only a rejected application can be submitted again. Current: " + status);
        }
        this.profession = newProfession;
        this.specialty = newSpecialty;
        this.licenseNumber = newLicenseNumber;
        this.status = ProfessionalProfileStatus.PENDING_REVIEW;
    }

    /** Takes a closed account off search. Nothing registered in the profile is removed. */
    public void withdrawFromSearch() {
        this.status = ProfessionalProfileStatus.REJECTED;
    }

    public void updateConsultationPrice(java.math.BigDecimal price) {
        this.consultationPrice = price;
    }

    public void setPaymentConfiguration(Set<PaymentMethod> methods, PaymentTiming timing) {
        this.acceptedPaymentMethods = methods != null ? methods : new HashSet<>();
        if (timing != null) this.paymentTiming = timing;
    }
}
