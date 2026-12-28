package com.consultafacil.core.security;

import com.consultafacil.domain.entity.ProfessionalProfile;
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

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CarePolicyProfessionalUpdateTest {

    private static final String PROFILE_ID = "profile-1";
    private static final String OWNER_ID = "owner-user";
    private static final String OTHER_ID = "other-user";

    @Mock
    AppointmentRepositoryPort appointmentRepository;

    @Mock
    ProfessionalProfileRepositoryPort professionalProfileRepository;

    CarePolicy policy;

    @BeforeEach
    void setUp() {
        policy = new CarePolicy(new RoleAuthorizationChecker(), appointmentRepository, professionalProfileRepository);
        User owner = User.builder().id(OWNER_ID).email("owner@email.com").name("Owner")
                .password("hashed").role(UserRole.PROFESSIONAL).build();
        ProfessionalProfile profile = ProfessionalProfile.builder().id(PROFILE_ID).user(owner).build();
        lenient().when(professionalProfileRepository.findById(PROFILE_ID)).thenReturn(Optional.of(profile));
    }

    private Authentication authFor(String userId, UserRole role) {
        User user = User.builder().id(userId).email(userId + "@email.com").name("U")
                .password("hashed").role(role).build();
        return new TestingAuthenticationToken(new CustomUserDetails(user), null, role.getAuthority());
    }

    @Test
    void owner_canUpdateOwnProfile() {
        assertThat(policy.canUpdateProfessionalProfile(authFor(OWNER_ID, UserRole.PROFESSIONAL), PROFILE_ID)).isTrue();
    }

    @Test
    void admin_canUpdateAnyProfile() {
        assertThat(policy.canUpdateProfessionalProfile(authFor(OTHER_ID, UserRole.ADMIN), PROFILE_ID)).isTrue();
    }

    @Test
    void otherProfessional_cannotUpdateProfile() {
        assertThat(policy.canUpdateProfessionalProfile(authFor(OTHER_ID, UserRole.PROFESSIONAL), PROFILE_ID)).isFalse();
    }

    @Test
    void patient_cannotUpdateProfileOfAnotherUser() {
        assertThat(policy.canUpdateProfessionalProfile(authFor(OTHER_ID, UserRole.PATIENT), PROFILE_ID)).isFalse();
    }

    @Test
    void unknownProfile_isDenied() {
        when(professionalProfileRepository.findById("missing")).thenReturn(Optional.empty());
        assertThat(policy.canUpdateProfessionalProfile(authFor(OWNER_ID, UserRole.PROFESSIONAL), "missing")).isFalse();
    }
}
