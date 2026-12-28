package com.consultafacil.core.security;

import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Patient-data access rules enforced by CarePolicy. Uses the real RoleAuthorizationChecker and a
 * real CustomUserDetails principal, so the caller-id comparison is exercised as in production.
 *
 * The "only CANCELED appointments" case is enforced by the repository query, so it is covered by
 * the integration test (PatientAccessAuthorizationIntegrationTest), not here.
 */
@ExtendWith(MockitoExtension.class)
class CarePolicyPatientAccessTest {

    static final String PROFESSIONAL_USER_ID = "prof-user-1";
    static final String OTHER_PROFESSIONAL_USER_ID = "prof-user-2";
    static final String PATIENT_USER_ID = "patient-user-1";
    static final String OTHER_PATIENT_USER_ID = "patient-user-2";
    static final String ADMIN_USER_ID = "admin-user-1";

    @Mock
    AppointmentRepositoryPort appointmentRepository;

    @Mock
    ProfessionalProfileRepositoryPort professionalProfileRepository;

    CarePolicy policy;

    @BeforeEach
    void setUp() {
        policy = new CarePolicy(new RoleAuthorizationChecker(), appointmentRepository, professionalProfileRepository);
    }

    private static Authentication authFor(String userId, UserRole role) {
        User user = User.builder().id(userId).role(role).build();
        return new TestingAuthenticationToken(
                new CustomUserDetails(user), "creds", new SimpleGrantedAuthority(role.getAuthority()));
    }

    // ── GET /patients/{userId} ────────────────────────────────────────────

    @Test
    void profileById_professionalWithoutAppointment_isDenied() {
        Authentication auth = authFor(PROFESSIONAL_USER_ID, UserRole.PROFESSIONAL);
        when(appointmentRepository.existsCareRelationshipBetweenUsers(PROFESSIONAL_USER_ID, PATIENT_USER_ID))
                .thenReturn(false);

        assertThat(policy.canViewPatientProfileById(auth, PATIENT_USER_ID)).isFalse();
    }

    @Test
    void profileById_professionalWithNonCancelledAppointment_isAllowed() {
        Authentication auth = authFor(PROFESSIONAL_USER_ID, UserRole.PROFESSIONAL);
        when(appointmentRepository.existsCareRelationshipBetweenUsers(PROFESSIONAL_USER_ID, PATIENT_USER_ID))
                .thenReturn(true);

        assertThat(policy.canViewPatientProfileById(auth, PATIENT_USER_ID)).isTrue();
    }

    @Test
    void profileById_patientReadingOwnProfile_isAllowedWithoutLookup() {
        Authentication auth = authFor(PATIENT_USER_ID, UserRole.PATIENT);

        assertThat(policy.canViewPatientProfileById(auth, PATIENT_USER_ID)).isTrue();
        verify(appointmentRepository, never()).existsCareRelationshipBetweenUsers(
                anyString(), anyString());
    }

    @Test
    void profileById_patientReadingAnotherPatient_isDenied() {
        Authentication auth = authFor(PATIENT_USER_ID, UserRole.PATIENT);

        assertThat(policy.canViewPatientProfileById(auth, OTHER_PATIENT_USER_ID)).isFalse();
        verify(appointmentRepository, never()).existsCareRelationshipBetweenUsers(
                anyString(), anyString());
    }

    @Test
    void profileById_admin_isAllowedWithoutLookup() {
        Authentication auth = authFor(ADMIN_USER_ID, UserRole.ADMIN);

        assertThat(policy.canViewPatientProfileById(auth, PATIENT_USER_ID)).isTrue();
        verify(appointmentRepository, never()).existsCareRelationshipBetweenUsers(
                anyString(), anyString());
    }

    @Test
    void profileById_nullAuthentication_isDenied() {
        assertThat(policy.canViewPatientProfileById(null, PATIENT_USER_ID)).isFalse();
    }

    // ── GET /patients/{userId}/medical-records ────────────────────────────

    @Test
    void medicalRecords_professionalWithoutAppointment_isDenied() {
        Authentication auth = authFor(PROFESSIONAL_USER_ID, UserRole.PROFESSIONAL);
        when(appointmentRepository.existsCareRelationshipBetweenUsers(PROFESSIONAL_USER_ID, PATIENT_USER_ID))
                .thenReturn(false);

        assertThat(policy.canViewPatientMedicalRecords(auth, PATIENT_USER_ID)).isFalse();
    }

    @Test
    void medicalRecords_professionalWithNonCancelledAppointment_isAllowed() {
        Authentication auth = authFor(PROFESSIONAL_USER_ID, UserRole.PROFESSIONAL);
        when(appointmentRepository.existsCareRelationshipBetweenUsers(PROFESSIONAL_USER_ID, PATIENT_USER_ID))
                .thenReturn(true);

        assertThat(policy.canViewPatientMedicalRecords(auth, PATIENT_USER_ID)).isTrue();
    }

    @Test
    void medicalRecords_patientReadingOwnRecord_isDenied() {
        Authentication auth = authFor(PATIENT_USER_ID, UserRole.PATIENT);

        assertThat(policy.canViewPatientMedicalRecords(auth, PATIENT_USER_ID)).isFalse();
    }

    @Test
    void medicalRecords_admin_isAllowed() {
        Authentication auth = authFor(ADMIN_USER_ID, UserRole.ADMIN);

        assertThat(policy.canViewPatientMedicalRecords(auth, PATIENT_USER_ID)).isTrue();
    }

    // ── GET /patients/professional/{userId} ───────────────────────────────

    @Test
    void professionalPatientList_ownUserId_isAllowed() {
        Authentication auth = authFor(PROFESSIONAL_USER_ID, UserRole.PROFESSIONAL);

        assertThat(policy.canViewProfessionalPatientList(auth, PROFESSIONAL_USER_ID)).isTrue();
    }

    @Test
    void professionalPatientList_otherProfessionalUserId_isDenied() {
        Authentication auth = authFor(PROFESSIONAL_USER_ID, UserRole.PROFESSIONAL);

        assertThat(policy.canViewProfessionalPatientList(auth, OTHER_PROFESSIONAL_USER_ID)).isFalse();
    }

    @Test
    void professionalPatientList_admin_isAllowed() {
        Authentication auth = authFor(ADMIN_USER_ID, UserRole.ADMIN);

        assertThat(policy.canViewProfessionalPatientList(auth, OTHER_PROFESSIONAL_USER_ID)).isTrue();
    }
}
