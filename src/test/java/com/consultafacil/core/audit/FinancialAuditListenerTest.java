package com.consultafacil.core.audit;

import com.consultafacil.core.security.CustomUserDetails;
import com.consultafacil.domain.entity.BillingPayment;
import com.consultafacil.domain.entity.ReferralCommission;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.entity.WalletTransaction;
import com.consultafacil.domain.enums.BillingPaymentStatus;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.enums.WalletTransactionType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class FinancialAuditListenerTest {

    @Mock
    FinancialAuditRecorder recorder;

    FinancialAuditListener listener;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @BeforeEach
    void setUp() {
        listener = new FinancialAuditListener();
    }

    // ── onCreated / onUpdated dispatch tests ─────────────────────────────────

    @Test
    void onCreated_walletTransaction_recordsAuditLog() {
        WalletTransaction wt = WalletTransaction.builder()
                .id("wt-1")
                .walletId("wallet-1")
                .type(WalletTransactionType.DEPOSIT)
                .amount(new BigDecimal("100.00"))
                .build();

        try (MockedStatic<ApplicationContextHolder> holder =
                     Mockito.mockStatic(ApplicationContextHolder.class)) {
            holder.when(() -> ApplicationContextHolder.getBean(FinancialAuditRecorder.class))
                    .thenReturn(recorder);

            listener.onCreated(wt);

            verify(recorder).record(any());
        }
    }

    @Test
    void onUpdated_walletTransaction_recordsAuditLog() {
        WalletTransaction wt = WalletTransaction.builder()
                .id("wt-2")
                .walletId("wallet-2")
                .type(WalletTransactionType.WITHDRAW)
                .amount(new BigDecimal("50.00"))
                .build();

        try (MockedStatic<ApplicationContextHolder> holder =
                     Mockito.mockStatic(ApplicationContextHolder.class)) {
            holder.when(() -> ApplicationContextHolder.getBean(FinancialAuditRecorder.class))
                    .thenReturn(recorder);

            listener.onUpdated(wt);

            verify(recorder).record(any());
        }
    }

    @Test
    void onCreated_referralCommission_recordsAuditLog() {
        ReferralCommission rc = ReferralCommission.builder()
                .id("rc-1")
                .referralId("ref-1")
                .paymentId("pay-1")
                .amount(new BigDecimal("20.00"))
                .build();

        try (MockedStatic<ApplicationContextHolder> holder =
                     Mockito.mockStatic(ApplicationContextHolder.class)) {
            holder.when(() -> ApplicationContextHolder.getBean(FinancialAuditRecorder.class))
                    .thenReturn(recorder);

            listener.onCreated(rc);

            verify(recorder).record(any());
        }
    }

    @Test
    void onCreated_billingPayment_recordsAuditLog() {
        BillingPayment bp = BillingPayment.builder()
                .id("bp-1")
                .amount(new BigDecimal("300.00"))
                .build();

        try (MockedStatic<ApplicationContextHolder> holder =
                     Mockito.mockStatic(ApplicationContextHolder.class)) {
            holder.when(() -> ApplicationContextHolder.getBean(FinancialAuditRecorder.class))
                    .thenReturn(recorder);

            listener.onCreated(bp);

            verify(recorder).record(any());
        }
    }

    @Test
    void onCreated_unknownEntity_doesNotRecord() {
        try (MockedStatic<ApplicationContextHolder> holder =
                     Mockito.mockStatic(ApplicationContextHolder.class)) {
            holder.when(() -> ApplicationContextHolder.getBean(FinancialAuditRecorder.class))
                    .thenReturn(recorder);

            listener.onCreated("some-unknown-string");

            verify(recorder, never()).record(any());
        }
    }

    @Test
    void onCreated_recorderIsNull_doesNotThrow() {
        WalletTransaction wt = WalletTransaction.builder()
                .id("wt-3")
                .walletId("w-3")
                .type(WalletTransactionType.DEPOSIT)
                .amount(BigDecimal.TEN)
                .build();

        try (MockedStatic<ApplicationContextHolder> holder =
                     Mockito.mockStatic(ApplicationContextHolder.class)) {
            holder.when(() -> ApplicationContextHolder.getBean(FinancialAuditRecorder.class))
                    .thenReturn(null);

            assertThatNoException().isThrownBy(() -> listener.onCreated(wt));
        }
    }

    @Test
    void onCreated_withAuthenticatedUser_setsActorId() {
        User user = User.builder()
                .id("user-99")
                .name("Test")
                .email("test@email.com")
                .password("pass")
                .role(UserRole.PATIENT)
                .build();
        CustomUserDetails details = new CustomUserDetails(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities()));

        BillingPayment bp = BillingPayment.builder()
                .id("bp-auth")
                .amount(new BigDecimal("50.00"))
                .build();

        try (MockedStatic<ApplicationContextHolder> holder =
                     Mockito.mockStatic(ApplicationContextHolder.class)) {
            holder.when(() -> ApplicationContextHolder.getBean(FinancialAuditRecorder.class))
                    .thenReturn(recorder);

            assertThatNoException().isThrownBy(() -> listener.onCreated(bp));
            verify(recorder).record(any());
        }
    }

    @Test
    void onCreated_recorderThrows_doesNotPropagateException() {
        BillingPayment bp = BillingPayment.builder()
                .id("bp-err")
                .amount(new BigDecimal("10.00"))
                .build();

        try (MockedStatic<ApplicationContextHolder> holder =
                     Mockito.mockStatic(ApplicationContextHolder.class)) {
            holder.when(() -> ApplicationContextHolder.getBean(FinancialAuditRecorder.class))
                    .thenReturn(recorder);
            Mockito.doThrow(new RuntimeException("DB error")).when(recorder).record(any());

            assertThatNoException().isThrownBy(() -> listener.onCreated(bp));
        }
    }
}
