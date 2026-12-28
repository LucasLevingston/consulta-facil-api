package com.consultafacil.core.security;

import com.consultafacil.domain.entity.BillingPayment;
import com.consultafacil.domain.entity.Invoice;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.billing.InvoiceRepositoryPort;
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

/** Who may read GET /billing/invoices/by-payment/{paymentId}. */
@ExtendWith(MockitoExtension.class)
class InvoicePolicyTest {

    static final String PAYMENT_ID = "payment-1";
    static final String PAYER_ID = "patient-1";

    @Mock InvoiceRepositoryPort invoiceRepository;

    InvoicePolicy policy;

    @BeforeEach
    void setUp() {
        policy = new InvoicePolicy(new RoleAuthorizationChecker(), invoiceRepository);
    }

    private static Authentication authFor(String userId, UserRole role) {
        User user = User.builder().id(userId).role(role).build();
        return new TestingAuthenticationToken(
                new CustomUserDetails(user), "creds", new SimpleGrantedAuthority(role.getAuthority()));
    }

    private void invoiceOfPaymentPayedBy(String payerId) {
        BillingPayment payment = BillingPayment.builder().id(PAYMENT_ID).payerId(payerId).build();
        Invoice invoice = Invoice.builder().id("invoice-1").payment(payment).invoiceNumber("INV-0001").build();
        when(invoiceRepository.findByPaymentId(PAYMENT_ID)).thenReturn(Optional.of(invoice));
    }

    @Test
    void admin_mayViewAnyInvoice_withoutLookup() {
        assertThat(policy.canViewInvoiceByPaymentId(authFor("admin-1", UserRole.ADMIN), PAYMENT_ID)).isTrue();

        verifyNoInteractions(invoiceRepository);
    }

    @Test
    void payer_mayViewTheirOwnInvoice() {
        invoiceOfPaymentPayedBy(PAYER_ID);

        assertThat(policy.canViewInvoiceByPaymentId(authFor(PAYER_ID, UserRole.PATIENT), PAYMENT_ID)).isTrue();
    }

    @Test
    void anotherPatient_isDeniedForSomeoneElsesInvoice() {
        invoiceOfPaymentPayedBy(PAYER_ID);

        assertThat(policy.canViewInvoiceByPaymentId(authFor("patient-2", UserRole.PATIENT), PAYMENT_ID)).isFalse();
    }

    @Test
    void professional_isDeniedForPatientsInvoice() {
        invoiceOfPaymentPayedBy(PAYER_ID);

        assertThat(policy.canViewInvoiceByPaymentId(authFor("prof-1", UserRole.PROFESSIONAL), PAYMENT_ID)).isFalse();
    }

    @Test
    void receptionist_isDeniedForInvoiceOfAnotherPayer() {
        invoiceOfPaymentPayedBy(PAYER_ID);

        assertThat(policy.canViewInvoiceByPaymentId(authFor("recep-1", UserRole.RECEPTIONIST), PAYMENT_ID)).isFalse();
    }

    @Test
    void unknownPayment_isDeniedForNonAdmin() {
        assertThat(policy.canViewInvoiceByPaymentId(authFor(PAYER_ID, UserRole.PATIENT), PAYMENT_ID)).isFalse();
    }

    @Test
    void invoiceWithoutPayer_isDeniedForNonAdmin() {
        invoiceOfPaymentPayedBy(null);

        assertThat(policy.canViewInvoiceByPaymentId(authFor(PAYER_ID, UserRole.PATIENT), PAYMENT_ID)).isFalse();
    }

    @Test
    void anonymousCaller_isDenied() {
        Authentication anonymous = new TestingAuthenticationToken("anonymousUser", "creds");

        assertThat(policy.canViewInvoiceByPaymentId(anonymous, PAYMENT_ID)).isFalse();
        verifyNoInteractions(invoiceRepository);
    }
}
