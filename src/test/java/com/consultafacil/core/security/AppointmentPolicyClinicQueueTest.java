package com.consultafacil.core.security;

import com.consultafacil.domain.entity.Clinic;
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

/** Who may read GET /clinics/{clinicId}/queue. */
@ExtendWith(MockitoExtension.class)
class AppointmentPolicyClinicQueueTest {

    static final String CLINIC_ID = "clinic-1";
    static final String OWNER_USER_ID = "owner-1";
    static final String OTHER_OWNER_USER_ID = "owner-2";
    static final String PROF_USER_ID = "prof-user-1";
    static final String PROF_PROFILE_ID = "prof-profile-1";
    static final String RECEPTIONIST_USER_ID = "recep-1";

    @Mock ProfessionalProfileRepositoryPort professionalProfileRepository;
    @Mock ClinicMemberRepositoryPort clinicMemberRepository;
    @Mock ClinicRepositoryPort clinicRepository;
    @Mock ClinicReceptionistRepositoryPort clinicReceptionistRepository;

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

    private void clinicOwnedBy(String clinicId, String ownerUserId) {
        User owner = User.builder().id(ownerUserId).role(UserRole.PROFESSIONAL).build();
        Clinic clinic = Clinic.builder().id(clinicId).name("Clinic").owner(owner).status("ACTIVE").build();
        when(clinicRepository.findById(clinicId)).thenReturn(Optional.of(clinic));
    }

    private void professionalHasProfile(String userId, String profileId) {
        ProfessionalProfile profile = new ProfessionalProfile();
        profile.setId(profileId);
        when(professionalProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
    }

    @Test
    void admin_mayViewAnyClinicQueue_withoutLookup() {
        assertThat(policy.canViewClinicQueue(authFor("admin-1", UserRole.ADMIN), CLINIC_ID)).isTrue();

        verifyNoInteractions(clinicRepository, clinicReceptionistRepository, professionalProfileRepository);
    }

    @Test
    void owner_mayViewQueueOfClinicTheyOwn() {
        clinicOwnedBy(CLINIC_ID, OWNER_USER_ID);

        assertThat(policy.canViewClinicQueue(authFor(OWNER_USER_ID, UserRole.PROFESSIONAL), CLINIC_ID)).isTrue();
    }

    @Test
    void activeMemberProfessional_mayViewQueueOfClinic() {
        clinicOwnedBy(CLINIC_ID, OWNER_USER_ID);
        professionalHasProfile(PROF_USER_ID, PROF_PROFILE_ID);
        when(clinicMemberRepository.existsByClinicIdAndProfessionalProfileId(CLINIC_ID, PROF_PROFILE_ID)).thenReturn(true);

        assertThat(policy.canViewClinicQueue(authFor(PROF_USER_ID, UserRole.PROFESSIONAL), CLINIC_ID)).isTrue();
    }

    @Test
    void professionalWithoutMembership_isDenied() {
        clinicOwnedBy(CLINIC_ID, OWNER_USER_ID);
        professionalHasProfile(PROF_USER_ID, PROF_PROFILE_ID);
        when(clinicMemberRepository.existsByClinicIdAndProfessionalProfileId(CLINIC_ID, PROF_PROFILE_ID)).thenReturn(false);

        assertThat(policy.canViewClinicQueue(authFor(PROF_USER_ID, UserRole.PROFESSIONAL), CLINIC_ID)).isFalse();
    }

    @Test
    void professionalWithoutProfile_isDenied() {
        clinicOwnedBy(CLINIC_ID, OWNER_USER_ID);
        when(professionalProfileRepository.findByUserId(PROF_USER_ID)).thenReturn(Optional.empty());

        assertThat(policy.canViewClinicQueue(authFor(PROF_USER_ID, UserRole.PROFESSIONAL), CLINIC_ID)).isFalse();
        verifyNoInteractions(clinicMemberRepository);
    }

    @Test
    void professionalOfAnotherClinic_isDeniedForThisQueue() {
        clinicOwnedBy(CLINIC_ID, OTHER_OWNER_USER_ID);
        professionalHasProfile(PROF_USER_ID, PROF_PROFILE_ID);
        when(clinicMemberRepository.existsByClinicIdAndProfessionalProfileId(CLINIC_ID, PROF_PROFILE_ID)).thenReturn(false);

        assertThat(policy.canViewClinicQueue(authFor(PROF_USER_ID, UserRole.PROFESSIONAL), CLINIC_ID)).isFalse();
    }

    @Test
    void receptionistOfClinic_mayViewItsQueue() {
        clinicOwnedBy(CLINIC_ID, OWNER_USER_ID);
        when(clinicReceptionistRepository.existsByClinicIdAndUserId(CLINIC_ID, RECEPTIONIST_USER_ID)).thenReturn(true);

        assertThat(policy.canViewClinicQueue(authFor(RECEPTIONIST_USER_ID, UserRole.RECEPTIONIST), CLINIC_ID)).isTrue();
    }

    @Test
    void receptionistOfAnotherClinic_isDenied() {
        clinicOwnedBy(CLINIC_ID, OWNER_USER_ID);
        when(clinicReceptionistRepository.existsByClinicIdAndUserId(CLINIC_ID, RECEPTIONIST_USER_ID)).thenReturn(false);

        assertThat(policy.canViewClinicQueue(authFor(RECEPTIONIST_USER_ID, UserRole.RECEPTIONIST), CLINIC_ID)).isFalse();
    }

    @Test
    void receptionistOfUnknownClinic_isDenied() {
        when(clinicReceptionistRepository.existsByClinicIdAndUserId("missing-clinic", RECEPTIONIST_USER_ID)).thenReturn(false);

        assertThat(policy.canViewClinicQueue(authFor(RECEPTIONIST_USER_ID, UserRole.RECEPTIONIST), "missing-clinic"))
                .isFalse();
    }

    @Test
    void patient_isDeniedEvenWhenNotOwner() {
        clinicOwnedBy(CLINIC_ID, OWNER_USER_ID);

        assertThat(policy.canViewClinicQueue(authFor("patient-1", UserRole.PATIENT), CLINIC_ID)).isFalse();
        verifyNoInteractions(clinicReceptionistRepository, professionalProfileRepository);
    }

    @Test
    void anonymousCaller_isDenied() {
        Authentication anonymous = new TestingAuthenticationToken("anonymousUser", "creds");

        assertThat(policy.canViewClinicQueue(anonymous, CLINIC_ID)).isFalse();
        verifyNoInteractions(clinicRepository, clinicReceptionistRepository);
    }
}
