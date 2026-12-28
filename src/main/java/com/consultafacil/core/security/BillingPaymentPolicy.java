package com.consultafacil.core.security;

import com.consultafacil.domain.entity.BillingPayment;
import com.consultafacil.domain.enums.OwnerType;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.billing.BillingPaymentRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component("billingPaymentPolicy")
@RequiredArgsConstructor
public class BillingPaymentPolicy {

    private final RoleAuthorizationChecker checker;
    private final BillingPaymentRepositoryPort paymentRepository;
    private final ClinicRepositoryPort clinicRepository;
    private final ProfessionalProfileRepositoryPort professionalProfileRepository;

    /** GET /billing/payments/{id}: admin, the payer, or the recipient owner. Unknown payments are denied for others. */
    public boolean canView(Authentication auth, String paymentId) {
        if (checker.is(auth, UserRole.ADMIN)) return true;
        String callerId = currentUserId(auth);
        if (callerId == null) return false;
        return findPayment(paymentId)
                .filter(payment -> isPayer(callerId, payment) || ownsRecipient(callerId, payment))
                .isPresent();
    }

    /** POST /billing/payments/{id}/cancel: admin or the payer. */
    public boolean canCancel(Authentication auth, String paymentId) {
        if (checker.is(auth, UserRole.ADMIN)) return true;
        String callerId = currentUserId(auth);
        if (callerId == null) return false;
        return findPayment(paymentId)
                .filter(payment -> isPayer(callerId, payment))
                .isPresent();
    }

    /** POST /billing/payments/{id}/refund: admin or the recipient owner. The payer is never allowed, even if also owner. */
    public boolean canRefund(Authentication auth, String paymentId) {
        if (checker.is(auth, UserRole.ADMIN)) return true;
        String callerId = currentUserId(auth);
        if (callerId == null) return false;
        return findPayment(paymentId)
                .filter(payment -> !isPayer(callerId, payment) && ownsRecipient(callerId, payment))
                .isPresent();
    }

    /**
     * Whether {@code callerId} is the recipient named by {@code ownerType}/{@code ownerId}.
     * DOCTOR: ownerId is the professional's user id (or their profile id). CLINIC: ownerId is a clinic whose
     * owner is the caller. LABORATORY: denied, because ExamLab has no owner relation in the model.
     */
    public boolean isRecipientOwner(String callerId, OwnerType ownerType, String ownerId) {
        if (callerId == null || ownerType == null || ownerId == null) return false;
        return switch (ownerType) {
            case DOCTOR -> callerId.equals(ownerId) || professionalProfileRepository.findById(ownerId)
                    .map(profile -> profile.getUser() != null && callerId.equals(profile.getUser().getId()))
                    .orElse(false);
            case CLINIC -> clinicRepository.findById(ownerId)
                    .map(clinic -> clinic.getOwner() != null && callerId.equals(clinic.getOwner().getId()))
                    .orElse(false);
            case LABORATORY -> false;
        };
    }

    private Optional<BillingPayment> findPayment(String paymentId) {
        return paymentId == null ? Optional.empty() : paymentRepository.findById(paymentId);
    }

    private boolean isPayer(String callerId, BillingPayment payment) {
        return callerId != null && callerId.equals(payment.getPayerId());
    }

    private boolean ownsRecipient(String callerId, BillingPayment payment) {
        return isRecipientOwner(callerId, payment.getOwnerType(), payment.getOwnerId());
    }

    private String currentUserId(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return null;
        if (auth.getPrincipal() instanceof CustomUserDetails principal) {
            return principal.getUserId();
        }
        return null;
    }
}
