package com.saudefacil.application.service.user;

import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.StoragePort;
import com.saudefacil.domain.port.out.auth.MagicLinkTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.PasswordResetTokenRepositoryPort;
import com.saudefacil.domain.port.out.auth.RefreshTokenRepositoryPort;
import com.saudefacil.domain.port.out.procedurerequest.ProcedureRequestRepositoryPort;
import com.saudefacil.domain.port.out.insurance.PatientInsuranceRepositoryPort;
import com.saudefacil.domain.port.out.whatsapp.WhatsAppConversationRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import com.saudefacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.saudefacil.domain.port.out.prescription.PrescriptionRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnonymizeUserServiceTest {

    @Mock UserRepositoryPort userRepository;
    @Mock com.saudefacil.application.service.subscription.SubscriptionAccountCloser subscriptionCloser;
    @Mock RefreshTokenRepositoryPort refreshTokens;
    @Mock PasswordResetTokenRepositoryPort passwordResetTokens;
    @Mock MagicLinkTokenRepositoryPort magicLinkTokens;
    @Mock StoragePort storage;
    @Mock ProcedureRequestRepositoryPort procedureRequests;
    @Mock ExamRequestRepositoryPort examRequests;
    @Mock PrescriptionRepositoryPort prescriptions;
    @Mock WhatsAppConversationRepositoryPort whatsAppConversations;
    @Mock PatientInsuranceRepositoryPort patientInsurances;

    AnonymizeUserService service;

    @BeforeEach
    void setUp() {
        service = new AnonymizeUserService(userRepository,
                new AccountCloser(refreshTokens, passwordResetTokens, magicLinkTokens, storage,
                        new ClinicalRecordsChecker(examRequests, prescriptions, procedureRequests),
                        whatsAppConversations, patientInsurances), subscriptionCloser);
    }

    private User buildUser() {
        return User.builder()
                .id("u-1")
                .name("João Silva")
                .email("joao@email.com")
                .password("hashed-password")
                .cpf("123.456.789-00")
                .phone("11999999999")
                .role(UserRole.PATIENT)
                .build();
    }

    @Test
    void anonymize_setsNameToRemovedUser() {
        User user = buildUser();
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        service.execute("u-1");

        assertThat(user.getName()).isEqualTo("Usuário Removido");
    }

    @Test
    void anonymize_setsAnonymizedEmail() {
        User user = buildUser();
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        service.execute("u-1");

        assertThat(user.getEmail()).isEqualTo("deleted-u-1@removed.saudefacil.invalid");
    }

    @Test
    void anonymize_nullifiesSensitiveFields() {
        User user = buildUser();
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        service.execute("u-1");

        assertThat(user.getCpf()).isNull();
        assertThat(user.getPhone()).isNull();
        assertThat(user.getPassword()).isNull();
    }

    @Test
    void anonymize_setsDeletedAt() {
        User user = buildUser();
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        service.execute("u-1");

        assertThat(user.getDeletedAt()).isNotNull();
    }

    @Test
    void anonymize_callsRepositorySave() {
        User user = buildUser();
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        service.execute("u-1");

        verify(userRepository).save(user);
    }

    @Test
    void anonymize_notFound_throwsResourceNotFoundException() {
        when(userRepository.findById("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void closingTheAccount_endsItsSubscription() {
        User user = User.builder().id("u-9").name("Ana").email("ana@email.com").role(UserRole.PROFESSIONAL).build();
        when(userRepository.findById("u-9")).thenReturn(Optional.of(user));

        service.execute("u-9");

        verify(subscriptionCloser).close("u-9");
    }
}
