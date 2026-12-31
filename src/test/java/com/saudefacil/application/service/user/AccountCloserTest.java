package com.saudefacil.application.service.user;

import com.saudefacil.domain.entity.Address;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.EmergencyContact;
import com.saudefacil.domain.entity.MedicalRecord;
import com.saudefacil.domain.entity.PatientDocument;
import com.saudefacil.domain.entity.PatientInsurance;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.DocumentType;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.port.out.StoragePort;
import com.saudefacil.domain.port.out.auth.MagicLinkTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.PasswordResetTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.RefreshTokenRepositoryPort;
import com.saudefacil.domain.port.out.insurance.PatientInsuranceRepositoryPort;
import com.saudefacil.domain.port.out.procedurerequest.ProcedureRequestRepositoryPort;
import com.saudefacil.domain.port.out.whatsapp.WhatsAppConversationRepositoryPort;
import com.saudefacil.domain.entity.ProcedureRequest;
import com.saudefacil.domain.entity.WhatsAppConversation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.saudefacil.domain.entity.ExamRequest;
import com.saudefacil.domain.entity.Prescription;
import com.saudefacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.saudefacil.domain.port.out.prescription.PrescriptionRepositoryPort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountCloserTest {

    @Mock RefreshTokenRepositoryPort refreshTokens;
    @Mock PasswordResetTokenRepositoryPort passwordResetTokens;
    @Mock MagicLinkTokenRepositoryPort magicLinkTokens;
    @Mock StoragePort storage;
    @Mock ProcedureRequestRepositoryPort procedureRequests;
    @Mock ExamRequestRepositoryPort examRequests;
    @Mock PrescriptionRepositoryPort prescriptions;
    @Mock WhatsAppConversationRepositoryPort whatsAppConversations;
    @Mock PatientInsuranceRepositoryPort patientInsurances;

    AccountCloser closer;

    @BeforeEach
    void setUp() {
        closer = new AccountCloser(refreshTokens, passwordResetTokens, magicLinkTokens, storage,
                new ClinicalRecordsChecker(examRequests, prescriptions, procedureRequests), whatsAppConversations,
                patientInsurances);
        lenient().when(prescriptions.findByPatientIdOrderByCreatedAtDesc(any(), any())).thenReturn(Page.empty());
    }

    private User.UserBuilder holder() {
        return User.builder().id("u-1").name("Pessoa Teste").email("teste@example.com").password("hash")
                .googleId("g-1").cpf("00000000000").phone("83900000000").birthDate(LocalDate.of(1990, 1, 1))
                .imageUrl("https://example.com/u-1.png").imageId("avatars/u-1.png")
                .address(Address.builder().id("a-1").build());
    }

    @Test
    void close_withoutRecords_deletesSessionsTokensPhotoAndAddress() {
        User user = holder().build();

        closer.close(user);

        verify(refreshTokens).deleteByUserId("u-1");
        verify(passwordResetTokens).deleteByUserId("u-1");
        verify(magicLinkTokens).deleteByUserId("u-1");
        verify(storage).deletePublic("avatars/u-1.png");
        assertThat(user.getImageUrl()).isNull();
        assertThat(user.getAddress()).isNull();
    }

    @Test
    void close_withoutClinicalRecords_anonymizes() {
        PatientProfile profile = PatientProfile.builder().build();
        profile.getEmergencyContacts().add(EmergencyContact.builder().id("c-1").build());
        User user = holder().patientProfile(profile).build();

        closer.close(user);

        assertThat(user.getName()).isEqualTo("Usuário Removido");
        assertThat(user.getEmail()).isEqualTo("deleted-u-1@removed.saudefacil.invalid");
        assertThat(user.getCpf()).isNull();
        assertThat(profile.getEmergencyContacts()).isEmpty();
    }

    @Test
    void close_withoutClinicalRecords_blanksInsuranceKeyedByAccountOrProfile() {
        PatientInsurance byAccount = PatientInsurance.builder().id("i-1").patientId("u-1")
                .memberNumber("123456").holderName("Pessoa Teste").validUntil(LocalDate.of(2030, 1, 1)).build();
        PatientInsurance byProfile = PatientInsurance.builder().id("i-2").patientId("p-1")
                .memberNumber("654321").holderName("Pessoa Teste").build();
        when(patientInsurances.findByPatientId("u-1")).thenReturn(List.of(byAccount));
        when(patientInsurances.findByPatientId("p-1")).thenReturn(List.of(byProfile));

        closer.close(holder().patientProfile(PatientProfile.builder().id("p-1").build()).build());

        assertThat(byAccount.getHolderName()).isEqualTo("Usuário Removido");
        assertThat(byAccount.getMemberNumber()).isEqualTo("REMOVIDO");
        assertThat(byAccount.getValidUntil()).isNull();
        assertThat(byProfile.getHolderName()).isEqualTo("Usuário Removido");
        assertThat(byProfile.getMemberNumber()).isEqualTo("REMOVIDO");
        verify(patientInsurances).save(byAccount);
        verify(patientInsurances).save(byProfile);
    }

    @Test
    void close_withRecords_keepsAddressEmergencyContactsAndInsurance() {
        PatientProfile profile = PatientProfile.builder().id("p-1").build();
        profile.getAppointments().add(Appointment.builder().id("ap-1").build());
        profile.getEmergencyContacts().add(EmergencyContact.builder().id("c-1").build());
        User user = holder().patientProfile(profile).build();
        Address address = user.getAddress();

        closer.close(user);

        assertThat(user.getAddress()).isSameAs(address);
        assertThat(profile.getEmergencyContacts()).hasSize(1);
        verifyNoInteractions(patientInsurances);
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
    void close_withAnyDocument_keepsIdentification() {
        PatientProfile profile = PatientProfile.builder().build();
        profile.getDocuments().add(PatientDocument.builder().id("d-1").documentType(DocumentType.RG).build());

        assertKept(holder().patientProfile(profile).build());
    }

    @Test
    void close_withExamWithoutAppointment_keepsIdentification() {
        when(examRequests.findByPatientId("p-1")).thenReturn(List.of(ExamRequest.builder().build()));

        assertKept(holder().patientProfile(PatientProfile.builder().id("p-1").build()).build());
    }

    @Test
    void close_withPrescriptionWithoutAppointment_keepsIdentification() {
        when(prescriptions.findByPatientIdOrderByCreatedAtDesc(eq("p-1"), any()))
                .thenReturn(new PageImpl<>(List.of(Prescription.builder().build())));

        assertKept(holder().patientProfile(PatientProfile.builder().id("p-1").build()).build());
    }

    @Test
    void close_professionalWithExamOnly_keepsIdentification() {
        when(examRequests.findByProfessionalUserId("u-1")).thenReturn(List.of(ExamRequest.builder().build()));
        User user = holder().build();
        user.setProfessionalProfile(ProfessionalProfile.builder().id("pr-1").user(user).build());

        assertKept(user);
    }

    @Test
    void close_professionalWhoAttended_keepsIdentificationAndProfileOffSearch() {
        ProfessionalProfile profile = ProfessionalProfile.builder()
                .status(ProfessionalProfileStatus.ACTIVE).bio("Texto").build();
        profile.getAppointments().add(Appointment.builder().id("ap-1").build());

        assertKept(withProfessional(profile));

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

        assertKept(withProfessional(ProfessionalProfile.builder().id("pr-1").build()));
    }

    @Test
    void close_detachesWhatsAppHistoryFromTheNumberWithoutRemovingIt() {
        WhatsAppConversation withNinthDigit = WhatsAppConversation.builder()
                .id("w-1").phoneNumber("+5583900000000").historyJson("[1]").build();
        WhatsAppConversation withoutNinthDigit = WhatsAppConversation.builder()
                .id("w-2").phoneNumber("+558300000000").historyJson("[2]").build();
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

    private User withProfessional(ProfessionalProfile profile) {
        User user = holder().professionalProfile(profile).build();
        profile.setUser(user);
        return user;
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
