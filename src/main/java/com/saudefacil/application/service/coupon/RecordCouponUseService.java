package com.saudefacil.application.service.coupon;

import com.saudefacil.application.port.in.coupon.RecordCouponUseUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.Coupon;
import com.saudefacil.domain.entity.CouponUse;
import com.saudefacil.domain.port.out.coupon.CouponRepositoryPort;
import com.saudefacil.domain.port.out.coupon.CouponUseRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecordCouponUseService implements RecordCouponUseUseCase {

    private final CouponRepositoryPort couponRepository;
    private final CouponUseRepositoryPort couponUseRepository;

    /**
     * Takes one use of the coupon for a subscription. The coupon row is locked first, so two authorizations
     * of the same coupon run one after another and the second sees the use of the first. Throws, and records
     * nothing, when the coupon has no use left for this user. Repeating the call for the same subscription
     * records nothing new.
     */
    @Override
    @Transactional
    public void execute(String couponId, String userId, String subscriptionId, BigDecimal discountApplied) {
        Optional<Coupon> found = couponRepository.findByIdForUpdate(couponId);
        if (found.isEmpty()) {
            log.warn("[Coupon] Coupon {} not found; no use recorded for subscriptionId={}", couponId, subscriptionId);
            return;
        }
        Coupon coupon = found.get();
        if (alreadyRecorded(couponId, subscriptionId)) {
            return;
        }
        if (couponUseRepository.countByUserIdAndCouponId(userId, couponId) >= coupon.getMaxUsesPerUser()) {
            throw new BadRequestException("Você já utilizou este cupom o número máximo de vezes permitido");
        }
        // Conditional UPDATE: 0 rows means the global limit is already reached.
        if (couponRepository.incrementCurrentUses(couponId) == 0) {
            throw new BadRequestException("Cupom esgotado");
        }

        CouponUse use = CouponUse.builder()
                .coupon(coupon)
                .userId(userId)
                .subscriptionId(subscriptionId)
                .discountApplied(discountApplied != null ? discountApplied : BigDecimal.ZERO)
                .build();
        couponUseRepository.save(use);

        log.info("[Coupon] Use recorded for couponId={} userId={} subscriptionId={}",
                couponId, userId, subscriptionId);
    }

    private boolean alreadyRecorded(String couponId, String subscriptionId) {
        return subscriptionId != null && couponUseRepository.findByCouponId(couponId).stream()
                .anyMatch(use -> subscriptionId.equals(use.getSubscriptionId()));
    }
}
