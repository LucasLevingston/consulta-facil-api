package com.saudefacil.adapter.out.persistence.coupon;

import com.saudefacil.domain.entity.CouponUse;
import com.saudefacil.domain.port.out.coupon.CouponUseRepositoryPort;
import com.saudefacil.domain.repository.coupon.CouponUseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CouponUseRepositoryAdapter implements CouponUseRepositoryPort {

    private final CouponUseRepository couponUseRepository;

    @Override
    public CouponUse save(CouponUse couponUse) {
        return couponUseRepository.save(couponUse);
    }

    @Override
    public long countByUserIdAndCouponId(String userId, String couponId) {
        return couponUseRepository.countByUserIdAndCouponId(userId, couponId);
    }

    @Override
    public List<CouponUse> findByCouponId(String couponId) {
        return couponUseRepository.findByCouponId(couponId);
    }
}
