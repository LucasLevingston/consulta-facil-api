package com.saudefacil.application.service.user;

import com.saudefacil.domain.entity.EmergencyContact;
import com.saudefacil.domain.entity.PatientDocument;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.DocumentType;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.port.out.StoragePort;
import com.saudefacil.domain.port.out.auth.MagicLinkTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.PasswordResetTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.RefreshTokenRepositoryPort;
import com.saudefacil.domain.port.out.whatsapp.WhatsAppConversationRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountDataEraserTest {

    @Mock RefreshTokenRepositoryPort refreshTokens;
    @Mock PasswordResetTokenRepositoryPort passwordResetTokens;
    @Mock MagicLinkTokenRepositoryPort magicLinkTokens;
    @Mock WhatsAppConversationRepositoryPort conversations;
    @Mock StoragePort storage;

    @InjectMocks AccountDataEraser eraser;

    @Test
    void erase_removesTokensChatHistoryAndAvatar() {
        User user = User.builder().id("u-1").phone("(83) 99999-0000").imageId("avatars/u-1.png").build();

        eraser.erase(user);

        verify(refreshTokens).deleteByUserId("u-1");
        verify(passwordResetTokens).deleteByUserId("u-1");
        verify(magicLinkTokens).deleteByUserId("u-1");
        verify(conversations).deleteByPhoneNumber("+5583999990000");
        verify(storage).deletePublic("avatars/u-1.png");
    }

    @Test
    void erase_removesIdentityDocumentsButKeepsPossiblyClinicalOnes() {
        PatientDocument identity = PatientDocument.builder().id("d-1").documentType(DocumentType.RG)
                .fileUrl("documents/rg.pdf").build();
        PatientDocument other = PatientDocument.builder().id("d-2").documentType(DocumentType.OTHER)
                .fileUrl("documents/laudo.pdf").build();
        PatientProfile profile = PatientProfile.builder().occupation("Teste").build();
        profile.getDocuments().add(identity);
        profile.getDocuments().add(other);
        profile.getEmergencyContacts().add(EmergencyContact.builder().id("c-1").build());
        when(storage.keyOf("documents/rg.pdf")).thenReturn("documents/rg.pdf");
        doThrow(new IllegalStateException("indisponível")).when(storage).delete("documents/rg.pdf");

        eraser.erase(User.builder().id("u-1").patientProfile(profile).build());

        assertThat(profile.getDocuments()).containsExactly(other);
        assertThat(profile.getEmergencyContacts()).isEmpty();
        assertThat(profile.getOccupation()).isNull();
    }

    @Test
    void erase_takesTheProfessionalProfileOffThePublicListing() {
        ProfessionalProfile profile = ProfessionalProfile.builder()
                .status(ProfessionalProfileStatus.ACTIVE).bio("Texto").address("Rua Exemplo").build();

        eraser.erase(User.builder().id("u-1").professionalProfile(profile).build());

        assertThat(profile.getStatus()).isEqualTo(ProfessionalProfileStatus.REJECTED);
        assertThat(profile.getBio()).isNull();
        assertThat(profile.getAddress()).isNull();
    }
}
