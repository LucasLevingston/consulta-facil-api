package com.saudefacil.domain.repository.billing;

import com.saudefacil.domain.entity.BillingPayment;
import com.saudefacil.domain.enums.BillingPaymentStatus;
import com.saudefacil.domain.enums.OwnerType;
import com.saudefacil.domain.enums.PaymentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface BillingPaymentRepository extends JpaRepository<BillingPayment, String> {
    List<BillingPayment> findByOwnerTypeAndOwnerId(OwnerType ownerType, String ownerId);
    List<BillingPayment> findByPayerIdOrderByCreatedAtDesc(String payerId);
    Page<BillingPayment> findByPaymentTypeAndStatus(PaymentType type, BillingPaymentStatus status, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<BillingPayment> findByGatewayPaymentId(String gatewayPaymentId);
}
