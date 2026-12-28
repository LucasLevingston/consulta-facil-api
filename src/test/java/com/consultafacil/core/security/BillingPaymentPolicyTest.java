package com.consultafacil.core.security;

import com.consultafacil.domain.entity.BillingPayment;
import com.consultafacil.domain.entity.Clinic;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.OwnerType;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.billing.BillingPaymentRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Who may read, cancel and refund a billing payment (GET /billing/payments/{id} and its POST actions). */
@ExtendWith(MockitoExtension.class)
class BillingPaymentPolicyTest {

    @Mock BillingPaymentRepositoryPort paymentRepository;
    @Mock ClinicRepositoryPort clinicRepository;
    @Mock ProfessionalProfileRepositoryPort professionalProfileRepository;

    BillingPaymentPolicy policy;

    @BeforeEach
    void setUp() {
        policy = new BillingPaymentPolicy(new RoleAuthorizationChecker(), paymentRepository,
                clinicRepository, professionalProfileRepository);
    }

    private Authentication authFor(String userId, UserRole role) {
        User user = User.builder().id(userId).role(role).build();
        return new TestingAuthenticationToken(
                new CustomUserDetails(user), "creds", new SimpleGrantedAuthority(role.getAuthority()));
    }

    private void paymentExists(String paymentId, String payerId, OwnerType ownerType, String ownerId) {
        BillingPayment payment = BillingPayment.builder()
                .id(paymentId).payerId(payerId).ownerType(ownerType).ownerId(ownerId).build();
        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));
    }

    private void doctorProfile(String profileId, String doctorUserId) {
        User doctor = User.builder().id(doctorUserId).role(UserRole.PROFESSIONAL).build();
        ProfessionalProfile profile = ProfessionalProfile.builder().id(profileId).user(doctor).build();
        when(professionalProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));
    }

    private void clinicOwnedBy(String clinicId, String ownerUserId) {
        User owner = User.builder().id(ownerUserId).role(UserRole.PROFESSIONAL).build();
        Clinic clinic = Clinic.builder().id(clinicId).name("Clinic").owner(owner).status("ACTIVE").build();
        when(clinicRepository.findById(clinicId)).thenReturn(Optional.of(clinic));
    }

    @Test
    void admin_mayViewCancelAndRefund_withoutLookup() {
        Authentication admin = authFor("admin-1", UserRole.ADMIN);

        assertThat(policy.canView(admin, "pay-1")).isTrue();
        assertThat(policy.canCancel(admin, "pay-1")).isTrue();
        assertThat(policy.canRefund(admin, "pay-1")).isTrue();
        verifyNoInteractions(paymentRepository);
    }

    @Test
    void payer_mayViewAndCancel_butNotRefund() {
        paymentExists("pay-1", "patient-1", OwnerType.DOCTOR, "doc-1");
        Authentication payer = authFor("patient-1", UserRole.PATIENT);

        assertThat(policy.canView(payer, "pay-1")).isTrue();
        assertThat(policy.canCancel(payer, "pay-1")).isTrue();
        assertThat(policy.canRefund(payer, "pay-1")).isFalse();
    }

    @Test
    void payerWhoIsAlsoRecipientOwner_cannotRefund() {
        paymentExists("pay-1", "doc-1", OwnerType.DOCTOR, "doc-1");
        Authentication selfDealer = authFor("doc-1", UserRole.PROFESSIONAL);

        assertThat(policy.canRefund(selfDealer, "pay-1")).isFalse();
        assertThat(policy.canView(selfDealer, "pay-1")).isTrue();
    }

    @Test
    void doctorRecipient_mayViewAndRefund_butNotCancel() {
        paymentExists("pay-1", "patient-1", OwnerType.DOCTOR, "doc-1");
        Authentication doctor = authFor("doc-1", UserRole.PROFESSIONAL);

        assertThat(policy.canView(doctor, "pay-1")).isTrue();
        assertThat(policy.canRefund(doctor, "pay-1")).isTrue();
        assertThat(policy.canCancel(doctor, "pay-1")).isFalse();
    }

    @Test
    void doctorOwnerIdMayBeProfessionalProfileId() {
        paymentExists("pay-1", "patient-1", OwnerType.DOCTOR, "prof-1");
        doctorProfile("prof-1", "doc-1");

        assertThat(policy.canRefund(authFor("doc-1", UserRole.PROFESSIONAL), "pay-1")).isTrue();
    }

    @Test
    void otherDoctor_isDeniedForSomeoneElsesRecipientPayment() {
        paymentExists("pay-1", "patient-1", OwnerType.DOCTOR, "prof-1");
        doctorProfile("prof-1", "doc-1");
        Authentication otherDoctor = authFor("doc-2", UserRole.PROFESSIONAL);

        assertThat(policy.canView(otherDoctor, "pay-1")).isFalse();
        assertThat(policy.canRefund(otherDoctor, "pay-1")).isFalse();
    }

    @Test
    void clinicOwner_mayViewAndRefund_butNotCancel() {
        paymentExists("pay-1", "patient-1", OwnerType.CLINIC, "clinic-1");
        clinicOwnedBy("clinic-1", "owner-1");
        Authentication owner = authFor("owner-1", UserRole.PROFESSIONAL);

        assertThat(policy.canView(owner, "pay-1")).isTrue();
        assertThat(policy.canRefund(owner, "pay-1")).isTrue();
        assertThat(policy.canCancel(owner, "pay-1")).isFalse();
    }

    @Test
    void laboratoryPayment_hasNoRecipientOwner_soOnlyAdminMayRefund() {
        paymentExists("pay-1", "patient-1", OwnerType.LABORATORY, "lab-1");

        assertThat(policy.canRefund(authFor("lab-user", UserRole.PROFESSIONAL), "pay-1")).isFalse();
        assertThat(policy.canView(authFor("lab-user", UserRole.PROFESSIONAL), "pay-1")).isFalse();
        assertThat(policy.canView(authFor("patient-1", UserRole.PATIENT), "pay-1")).isTrue();
    }

    @Test
    void stranger_isDeniedAllActions() {
        paymentExists("pay-1", "patient-1", OwnerType.DOCTOR, "doc-1");
        Authentication stranger = authFor("patient-2", UserRole.PATIENT);

        assertThat(policy.canView(stranger, "pay-1")).isFalse();
        assertThat(policy.canCancel(stranger, "pay-1")).isFalse();
        assertThat(policy.canRefund(stranger, "pay-1")).isFalse();
    }

    @Test
    void unknownPayment_isDeniedForNonAdmin() {
        Authentication patient = authFor("patient-1", UserRole.PATIENT);

        assertThat(policy.canView(patient, "missing")).isFalse();
        assertThat(policy.canCancel(patient, "missing")).isFalse();
        assertThat(policy.canRefund(patient, "missing")).isFalse();
    }

    @Test
    void anonymousCaller_isDenied() {
        Authentication anonymous = new TestingAuthenticationToken("anonymousUser", "creds");

        assertThat(policy.canView(anonymous, "pay-1")).isFalse();
        assertThat(policy.canCancel(anonymous, "pay-1")).isFalse();
        assertThat(policy.canRefund(anonymous, "pay-1")).isFalse();
        verifyNoInteractions(paymentRepository);
    }

    @Test
    void isRecipientOwner_withMissingInputs_isFalseWithoutLookup() {
        assertThat(policy.isRecipientOwner(null, OwnerType.DOCTOR, "doc-1")).isFalse();
        assertThat(policy.isRecipientOwner("doc-1", null, "doc-1")).isFalse();
        assertThat(policy.isRecipientOwner("doc-1", OwnerType.DOCTOR, null)).isFalse();
        verifyNoInteractions(professionalProfileRepository, clinicRepository);
    }

    @Test
    void isRecipientOwner_doctorUserIdMatchesWithoutProfileLookup() {
        assertThat(policy.isRecipientOwner("doc-1", OwnerType.DOCTOR, "doc-1")).isTrue();
        verifyNoInteractions(professionalProfileRepository);
    }
}
