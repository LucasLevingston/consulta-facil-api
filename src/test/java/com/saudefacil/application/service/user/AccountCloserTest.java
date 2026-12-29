package com.saudefacil.application.service.user;

import com.saudefacil.domain.entity.Address;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.EmergencyContact;
import com.saudefacil.domain.entity.MedicalRecord;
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
import com.saudefacil.domain.port.out.procedurerequest.ProcedureRequestRepositoryPort;
import com.saudefacil.domain.port.out.whatsapp.WhatsAppConversationRepositoryPort;
import com.saudefacil.domain.entity.ProcedureRequest;
import com.saudefacil.domain.entity.WhatsAppConversation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountCloserTest {

    @Mock RefreshTokenRepositoryPort refreshTokens;
    @Mock PasswordResetTokenRepositoryPort passwordResetTokens;
    @Mock MagicLinkTokenRepositoryPort magicLinkTokens;
    @Mock StoragePort storage;
    @Mock ProcedureRequestRepositoryPort procedureRequests;
    @Mock WhatsAppConversationRepositoryPort whatsAppConversations;

    @InjectMocks AccountCloser closer;

    private User.UserBuilder holder() {
        return User.builder().id("u-1").name("Pessoa Teste").email("teste@example.com").password("hash")
                .googleId("g-1").cpf("00000000000").phone("83900000000").birthDate(LocalDate.of(1990, 1, 1))
                .imageUrl("https://example.com/u-1.png").imageId("avatars/u-1.png")
                .address(Address.builder().id("a-1").build());
    }

    @Test
    void close_deletesOnlySessionsTokensAndPhoto() {
        User user = holder().build();

        closer.close(user);

        verify(refreshTokens).deleteByUserId("u-1");
        verify(passwordResetTokens).deleteByUserId("u-1");
        verify(magicLinkTokens).deleteByUserId("u-1");
        verify(storage).deletePublic("avatars/u-1.png");
        assertThat(user.getImageUrl()).isNull();
        assertThat(user.getAddress()).isNotNull();
    }

    @Test
    void close_withoutClinicalRecords_anonymizes() {
        PatientProfile profile = PatientProfile.builder().build();
        profile.getDocuments().add(PatientDocument.builder().id("d-1").documentType(DocumentType.RG).build());
        profile.getEmergencyContacts().add(EmergencyContact.builder().id("c-1").build());
        User user = holder().patientProfile(profile).build();

        closer.close(user);

        assertThat(user.getName()).isEqualTo("Usuário Removido");
        assertThat(user.getEmail()).isEqualTo("deleted-u-1@removed.saudefacil.invalid");
        assertThat(user.getCpf()).isNull();
        assertThat(profile.getDocuments()).hasSize(1);
        assertThat(profile.getEmergencyContacts()).hasSize(1);
    }

    @Test
    void close_withAppointments_keepsIdentificationAndBlocksAccess() {
        PatientProfile profile = PatientProfile.builder().build();
        profile.getAppointments().add(Appointment.builder().id("ap-1").build());

        assertKept(holder().patientProfile(profile).build());
    }

    @Test
    void close_withMedicalRecord_keepsIdentification() {
        assertKept(holder().patientProfile(PatientProfile.builder()
                .medicalRecord(MedicalRecord.builder().id("m-1").build()).build()).build());
    }

    @Test
    void close_professionalWhoAttended_keepsIdentificationAndProfileOffSearch() {
        ProfessionalProfile profile = ProfessionalProfile.builder()
                .status(ProfessionalProfileStatus.ACTIVE).bio("Texto").build();
        profile.getAppointments().add(Appointment.builder().id("ap-1").build());

        assertKept(holder().professionalProfile(profile).build());

        assertThat(profile.getStatus()).isEqualTo(ProfessionalProfileStatus.REJECTED);
        assertThat(profile.getBio()).isEqualTo("Texto");
    }

    @Test
    void close_storageFailure_stillCloses() {
        doThrow(new IllegalStateException("fora do ar")).when(storage).deletePublic("avatars/u-1.png");
        User user = holder().build();

        closer.close(user);

        assertThat(user.getDeletedAt()).isNotNull();
    }

    @Test
    void close_withProcedureRequestOnly_keepsIdentification() {
        when(procedureRequests.findByPatientId("p-1")).thenReturn(List.of(ProcedureRequest.builder().build()));

        assertKept(holder().patientProfile(PatientProfile.builder().id("p-1").build()).build());
    }

    @Test
    void close_professionalWithProcedureRequestOnly_keepsIdentification() {
        when(procedureRequests.findByProfessionalId("pr-1")).thenReturn(List.of(ProcedureRequest.builder().build()));

        assertKept(holder().professionalProfile(ProfessionalProfile.builder().id("pr-1").build()).build());
    }

    @Test
    void close_detachesWhatsAppHistoryFromTheNumberWithoutRemovingIt() {
        WhatsAppConversation withNinthDigit = WhatsAppConversation.builder()
                .phoneNumber("+5583900000000").historyJson("[1]").build();
        WhatsAppConversation withoutNinthDigit = WhatsAppConversation.builder()
                .phoneNumber("+558300000000").historyJson("[2]").build();
        when(whatsAppConversations.findByPhoneNumber("+5583900000000")).thenReturn(Optional.of(withNinthDigit));
        when(whatsAppConversations.findByPhoneNumber("+558300000000")).thenReturn(Optional.of(withoutNinthDigit));

        closer.close(holder().build());

        assertThat(withNinthDigit.getPhoneNumber()).isEqualTo("closed:+5583900000000:u-1");
        assertThat(withoutNinthDigit.getPhoneNumber()).isEqualTo("closed:+558300000000:u-1");
        assertThat(withNinthDigit.getHistoryJson()).isEqualTo("[1]");
        assertThat(withNinthDigit.getPhoneNumber()).hasSizeLessThanOrEqualTo(50);
        verify(whatsAppConversations).save(withNinthDigit);
        verify(whatsAppConversations).save(withoutNinthDigit);
    }

    private void assertKept(User user) {
        closer.close(user);

        assertThat(user.getName()).isEqualTo("Pessoa Teste");
        assertThat(user.getEmail()).isEqualTo("teste@example.com");
        assertThat(user.getCpf()).isEqualTo("00000000000");
        assertThat(user.getBirthDate()).isNotNull();
        assertThat(user.getPassword()).isNull();
        assertThat(user.getGoogleId()).isNull();
        assertThat(user.isEmailNotificationsEnabled()).isFalse();
        assertThat(user.isWhatsappNotificationsEnabled()).isFalse();
        assertThat(user.getDeletedAt()).isNotNull();
    }
}
