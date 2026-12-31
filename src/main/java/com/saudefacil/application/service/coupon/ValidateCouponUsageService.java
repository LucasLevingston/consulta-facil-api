package com.saudefacil.application.service.coupon;

import com.saudefacil.api.dto.billing.coupon.CouponValidationResultDTO;
import com.saudefacil.application.port.in.coupon.ValidateCouponUsageUseCase;
import com.saudefacil.domain.entity.Coupon;
import com.saudefacil.domain.enums.CouponStatus;
import com.saudefacil.domain.enums.CouponType;
import com.saudefacil.domain.port.out.coupon.CouponRepositoryPort;
import com.saudefacil.domain.port.out.coupon.CouponUsageRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ValidateCouponUsageService implements ValidateCouponUsageUseCase {

    private final CouponRepositoryPort couponRepository;
    private final CouponUsageRepositoryPort couponUsageRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public CouponValidationResultDTO execute(String code, String userId, BigDecimal amount) {
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code).orElse(null);
        if (coupon == null) {
            return CouponValidationResultDTO.invalid("Cupom inválido");
        }

        if (coupon.getStatus() != CouponStatus.ACTIVE) {
            return CouponValidationResultDTO.invalid("Cupom inativo");
        }

        // Coupon dates are typed in business local time: compare them with the business clock.
        LocalDateTime now = LocalDateTime.now(clock);
        if (coupon.getStartsAt() != null && now.isBefore(coupon.getStartsAt())) {
            return CouponValidationResultDTO.invalid("Cupom ainda não está ativo");
        }
        if (coupon.getExpiresAt() != null && now.isAfter(coupon.getExpiresAt())) {
            return CouponValidationResultDTO.invalid("Cupom expirado");
        }

        if (coupon.getMaxUses() != null && coupon.getCurrentUses() >= coupon.getMaxUses()) {
            return CouponValidationResultDTO.invalid("Cupom esgotado");
        }

        long userUses = couponUsageRepository.countByUserIdAndCouponId(userId, coupon.getId());
        if (userUses >= coupon.getMaxUsesPerUser()) {
            return CouponValidationResultDTO.invalid("Você já utilizou este cupom o número máximo de vezes permitido");
        }

        BigDecimal discount = calculateDiscount(coupon, amount);
        return CouponValidationResultDTO.valid(discount, amount.subtract(discount), coupon.getCode());
    }

    private BigDecimal calculateDiscount(Coupon coupon, BigDecimal amount) {
        if (coupon.getType() == CouponType.PERCENT) {
            return amount.multiply(coupon.getValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }
        return coupon.getValue().min(amount);
    }
}
