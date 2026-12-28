package com.consultafacil.core.security;

import com.consultafacil.domain.entity.Invoice;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.billing.InvoiceRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("invoicePolicy")
@RequiredArgsConstructor
public class InvoicePolicy {

    private final RoleAuthorizationChecker checker;
    private final InvoiceRepositoryPort invoiceRepository;

    /**
     * Invoice of a payment: admin, or the user who paid it (the payment's payer). Anyone else, including
     * a caller whose invoice does not exist, is denied.
     */
    public boolean canViewInvoiceByPaymentId(Authentication auth, String paymentId) {
        if (checker.is(auth, UserRole.ADMIN)) return true;
        String callerUserId = currentUserId(auth);
        if (callerUserId == null || paymentId == null) return false;
        return invoiceRepository.findByPaymentId(paymentId)
                .map(Invoice::getPayment)
                .map(payment -> callerUserId.equals(payment.getPayerId()))
                .orElse(false);
    }

    private static String currentUserId(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return null;
        if (auth.getPrincipal() instanceof CustomUserDetails principal) {
            return principal.getUserId();
        }
        return null;
    }
}
