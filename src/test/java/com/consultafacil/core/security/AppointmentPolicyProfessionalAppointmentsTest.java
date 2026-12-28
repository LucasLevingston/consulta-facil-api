package com.consultafacil.core.security;

import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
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

/** Who may list GET /appointments/professional/{professionalProfileId}. */
@ExtendWith(MockitoExtension.class)
class AppointmentPolicyProfessionalAppointmentsTest {

    static final String OWN_USER_ID = "prof-user-1";
    static final String OWN_PROFILE_ID = "prof-profile-1";
    static final String OTHER_PROFESSIONAL_PROFILE_ID = "prof-profile-2";

    @Mock
    ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Mock
    ClinicMemberRepositoryPort clinicMemberRepository;

    @Mock
    ClinicRepositoryPort clinicRepository;

    @Mock
    ClinicReceptionistRepositoryPort clinicReceptionistRepository;

    AppointmentPolicy policy;

    @BeforeEach
    void setUp() {
        policy = new AppointmentPolicy(new RoleAuthorizationChecker(), professionalProfileRepository,
                clinicMemberRepository, clinicRepository, clinicReceptionistRepository);
    }

    private static Authentication authFor(String userId, UserRole role) {
        User user = User.builder().id(userId).role(role).build();
        return new TestingAuthenticationToken(
                new CustomUserDetails(user), "creds", new SimpleGrantedAuthority(role.getAuthority()));
    }

    private void professionalHasProfile(String userId, String profileId) {
        ProfessionalProfile profile = new ProfessionalProfile();
        profile.setId(profileId);
        when(professionalProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
    }

    @Test
    void admin_mayViewAnyProfessionalProfile_withoutLookup() {
        Authentication admin = authFor("admin-1", UserRole.ADMIN);

        assertThat(policy.canViewProfessionalAppointments(admin, OTHER_PROFESSIONAL_PROFILE_ID)).isTrue();
        verifyNoInteractions(professionalProfileRepository);
    }

    @Test
    void professional_mayViewOwnProfile() {
        professionalHasProfile(OWN_USER_ID, OWN_PROFILE_ID);
        Authentication professional = authFor(OWN_USER_ID, UserRole.PROFESSIONAL);

        assertThat(policy.canViewProfessionalAppointments(professional, OWN_PROFILE_ID)).isTrue();
    }

    @Test
    void professional_isDeniedForAnotherProfessionalsProfile() {
        professionalHasProfile(OWN_USER_ID, OWN_PROFILE_ID);
        Authentication professional = authFor(OWN_USER_ID, UserRole.PROFESSIONAL);

        assertThat(policy.canViewProfessionalAppointments(professional, OTHER_PROFESSIONAL_PROFILE_ID)).isFalse();
    }

    @Test
    void professional_isDeniedForUnknownProfileId() {
        professionalHasProfile(OWN_USER_ID, OWN_PROFILE_ID);
        Authentication professional = authFor(OWN_USER_ID, UserRole.PROFESSIONAL);

        assertThat(policy.canViewProfessionalAppointments(professional, "non-existent-id")).isFalse();
    }

    @Test
    void professional_withoutProfile_isDenied() {
        when(professionalProfileRepository.findByUserId(OWN_USER_ID)).thenReturn(Optional.empty());
        Authentication professional = authFor(OWN_USER_ID, UserRole.PROFESSIONAL);

        assertThat(policy.canViewProfessionalAppointments(professional, OWN_PROFILE_ID)).isFalse();
    }

    @Test
    void patient_isDeniedEvenForOwnUserId() {
        Authentication patient = authFor("patient-user-1", UserRole.PATIENT);

        assertThat(policy.canViewProfessionalAppointments(patient, OWN_PROFILE_ID)).isFalse();
        verifyNoInteractions(professionalProfileRepository);
    }

    @Test
    void professional_mayViewActiveMemberOfClinicTheyOwn() {
        when(professionalProfileRepository.findByUserId(OWN_USER_ID)).thenReturn(Optional.empty());
        when(clinicMemberRepository.isMemberOfClinicOwnedBy(OTHER_PROFESSIONAL_PROFILE_ID, OWN_USER_ID)).thenReturn(true);
        Authentication owner = authFor(OWN_USER_ID, UserRole.PROFESSIONAL);

        assertThat(policy.canViewProfessionalAppointments(owner, OTHER_PROFESSIONAL_PROFILE_ID)).isTrue();
    }

    @Test
    void professional_isDeniedForMemberOfClinicTheyDoNotOwn() {
        // Same clinic, but the caller is a plain member: the repository answers false for non-owners.
        professionalHasProfile(OWN_USER_ID, OWN_PROFILE_ID);
        when(clinicMemberRepository.isMemberOfClinicOwnedBy(OTHER_PROFESSIONAL_PROFILE_ID, OWN_USER_ID)).thenReturn(false);
        Authentication member = authFor(OWN_USER_ID, UserRole.PROFESSIONAL);

        assertThat(policy.canViewProfessionalAppointments(member, OTHER_PROFESSIONAL_PROFILE_ID)).isFalse();
    }

    @Test
    void professional_isDeniedForPendingInviteOnly() {
        // A pending invite is a notification, so there is no membership row: the repository answers false.
        professionalHasProfile(OWN_USER_ID, OWN_PROFILE_ID);
        when(clinicMemberRepository.isMemberOfClinicOwnedBy(OTHER_PROFESSIONAL_PROFILE_ID, OWN_USER_ID)).thenReturn(false);
        Authentication owner = authFor(OWN_USER_ID, UserRole.PROFESSIONAL);

        assertThat(policy.canViewProfessionalAppointments(owner, OTHER_PROFESSIONAL_PROFILE_ID)).isFalse();
    }
}
