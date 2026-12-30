package com.saudefacil.application.service.coupon;

import com.saudefacil.api.dto.billing.coupon.CouponUsageResponseDTO;
import com.saudefacil.api.dto.billing.coupon.CouponValidationResultDTO;
import com.saudefacil.application.port.in.coupon.ApplyCouponUseCase;
import com.saudefacil.application.port.in.coupon.ValidateCouponUsageUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.Coupon;
import com.saudefacil.domain.entity.CouponUsage;
import com.saudefacil.domain.port.out.coupon.CouponRepositoryPort;
import com.saudefacil.domain.port.out.coupon.CouponUsageRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class ApplyCouponService implements ApplyCouponUseCase {

    private final CouponRepositoryPort couponRepository;
    private final CouponUsageRepositoryPort couponUsageRepository;
    private final ValidateCouponUsageUseCase validateCouponUsageUseCase;
    private final CouponUsageMapper mapper;

    @Override
    @Transactional
    public CouponUsageResponseDTO execute(String code, String userId, String paymentId, BigDecimal amount) {
        // Lock the coupon row first: concurrent applies of the same coupon wait here, so the per-user
        // count and the global limit checked by validation see the usages already committed.
        Coupon coupon = couponRepository.findByCodeIgnoreCaseForUpdate(code)
                .orElseThrow(() -> new BadRequestException("Cupom inválido: Cupom inválido"));

        CouponValidationResultDTO result = validateCouponUsageUseCase.execute(code, userId, amount);
        if (!result.isValid()) {
            throw new BadRequestException("Cupom inválido: " + result.getMessage());
        }

        // Conditional UPDATE: 0 rows means another request took the last use after validation.
        // Throwing rolls back the transaction, so no usage row or discount is recorded.
        if (couponRepository.incrementCurrentUses(coupon.getId()) == 0) {
            throw new BadRequestException("Cupom inválido: Cupom esgotado");
        }

        CouponUsage usage = CouponUsage.builder()
                .coupon(coupon)
                .userId(userId)
                .paymentId(paymentId)
                .discountAmount(result.getDiscountAmount())
                .build();

        return mapper.toDTO(couponUsageRepository.save(usage));
    }
}
