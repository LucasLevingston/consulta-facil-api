package com.saudefacil.application.service.user;

import com.saudefacil.domain.entity.Address;
import com.saudefacil.domain.entity.EmergencyContact;
import com.saudefacil.domain.entity.PatientDocument;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalEducation;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.DocumentType;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.port.out.auth.MagicLinkTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.PasswordResetTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.RefreshTokenRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AccountAccessRevokerTest {

    @Mock RefreshTokenRepositoryPort refreshTokens;
    @Mock PasswordResetTokenRepositoryPort passwordResetTokens;
    @Mock MagicLinkTokenRepositoryPort magicLinkTokens;

    @InjectMocks AccountAccessRevoker revoker;

    @Test
    void revoke_endsSessionsAndPendingAccessLinks() {
        revoker.revoke(User.builder().id("u-1").build());

        verify(refreshTokens).deleteByUserId("u-1");
        verify(passwordResetTokens).deleteByUserId("u-1");
        verify(magicLinkTokens).deleteByUserId("u-1");
    }

    @Test
    void revoke_keepsThePatientRecords() {
        PatientProfile profile = PatientProfile.builder().occupation("Teste").build();
        profile.getDocuments().add(PatientDocument.builder().id("d-1").documentType(DocumentType.RG).build());
        profile.getEmergencyContacts().add(EmergencyContact.builder().id("c-1").build());
        Address address = Address.builder().id("a-1").build();
        User user = User.builder().id("u-1").address(address).patientProfile(profile)
                .imageId("avatars/u-1.png").build();

        revoker.revoke(user);

        assertThat(profile.getDocuments()).hasSize(1);
        assertThat(profile.getEmergencyContacts()).hasSize(1);
        assertThat(profile.getOccupation()).isEqualTo("Teste");
        assertThat(user.getAddress()).isSameAs(address);
        assertThat(user.getImageId()).isEqualTo("avatars/u-1.png");
    }

    @Test
    void revoke_takesTheProfessionalOffSearchKeepingTheProfile() {
        ProfessionalProfile profile = ProfessionalProfile.builder()
                .status(ProfessionalProfileStatus.ACTIVE).bio("Texto").address("Rua Exemplo").build();
        profile.getEducation().add(new ProfessionalEducation());

        revoker.revoke(User.builder().id("u-1").professionalProfile(profile).build());

        assertThat(profile.getStatus()).isEqualTo(ProfessionalProfileStatus.REJECTED);
        assertThat(profile.getBio()).isEqualTo("Texto");
        assertThat(profile.getAddress()).isEqualTo("Rua Exemplo");
        assertThat(profile.getEducation()).hasSize(1);
    }
}
