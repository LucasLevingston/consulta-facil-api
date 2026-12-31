package com.saudefacil.application.service.user;

import com.saudefacil.core.exception.BadRequestException;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeleteUserServiceTest {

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

    DeleteUserService service;

    @BeforeEach
    void setUp() {
        service = new DeleteUserService(userRepository,
                new AccountCloser(refreshTokens, passwordResetTokens, magicLinkTokens, storage,
                        new ClinicalRecordsChecker(examRequests, prescriptions, procedureRequests),
                        whatsAppConversations, patientInsurances), subscriptionCloser);
    }

    @Test
    void deleteUser_found_anonymizesAndSaves() {
        User user = User.builder().id("u-1").name("João").email("joao@email.com")
                .password("hashed").role(UserRole.PATIENT).build();
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        service.execute("u-1", "admin-1");

        verify(userRepository).save(user);
        assertThat(user.getDeletedAt()).isNotNull();
        assertThat(user.getName()).isEqualTo("Usuário Removido");
        assertThat(user.getEmail()).isEqualTo("deleted-u-1@removed.saudefacil.invalid");
        assertThat(user.getCpf()).isNull();
        assertThat(user.getPhone()).isNull();
        assertThat(user.getPassword()).isNull();
    }

    @Test
    void deleteUser_notFound_throwsResourceNotFound() {
        when(userRepository.findById("bad")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.execute("bad", "admin-1"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void closingTheAccount_endsItsSubscription() {
        User user = User.builder().id("u-9").name("Ana").email("ana@email.com").role(UserRole.PROFESSIONAL).build();
        when(userRepository.findById("u-9")).thenReturn(Optional.of(user));

        service.execute("u-9", "admin-1");

        verify(subscriptionCloser).close("u-9");
    }

    @Test
    void deleteOwnAccount_throwsBadRequest_andTouchesNothing() {
        assertThatThrownBy(() -> service.execute("admin-1", "admin-1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("própria conta");

        verify(userRepository, never()).findById(any());
        verify(subscriptionCloser, never()).close(any());
    }

    @Test
    void deleteLastActiveAdmin_throwsBadRequest_andKeepsAccount() {
        User admin = User.builder().id("admin-2").name("Root").email("root@e.com")
                .password("hashed").role(UserRole.ADMIN).build();
        when(userRepository.findById("admin-2")).thenReturn(Optional.of(admin));
        when(userRepository.countActiveByRole(UserRole.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.execute("admin-2", "admin-1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("último administrador");

        verify(userRepository, never()).save(any());
        verify(subscriptionCloser, never()).close(any());
        assertThat(admin.getDeletedAt()).isNull();
    }

    @Test
    void deleteAdmin_whenAnotherActiveAdminExists_isAllowed() {
        User admin = User.builder().id("admin-2").name("Root").email("root@e.com")
                .password("hashed").role(UserRole.ADMIN).build();
        when(userRepository.findById("admin-2")).thenReturn(Optional.of(admin));
        when(userRepository.countActiveByRole(UserRole.ADMIN)).thenReturn(2L);
        when(userRepository.save(any(User.class))).thenReturn(admin);

        service.execute("admin-2", "admin-1");

        verify(userRepository).save(admin);
        assertThat(admin.getDeletedAt()).isNotNull();
    }
}
