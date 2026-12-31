package com.saudefacil.adapter.out.persistence.coupon;

import com.saudefacil.domain.entity.Coupon;
import com.saudefacil.domain.port.out.coupon.CouponRepositoryPort;
import com.saudefacil.domain.repository.coupon.CouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class CouponRepositoryAdapter implements CouponRepositoryPort {

    private final CouponRepository couponRepository;

    @Override
    public Coupon save(Coupon coupon) {
        return couponRepository.save(coupon);
    }

    @Override
    public Optional<Coupon> findById(String id) {
        return couponRepository.findById(id);
    }

    @Override
    public Optional<Coupon> findByCodeIgnoreCase(String code) {
        return couponRepository.findByCodeIgnoreCase(code);
    }

    @Override
    public Optional<Coupon> findByCodeIgnoreCaseForUpdate(String code) {
        return couponRepository.findByCodeIgnoreCaseForUpdate(code);
    }

    @Override
    public Optional<Coupon> findByIdForUpdate(String id) {
        return couponRepository.findByIdForUpdate(id);
    }

    @Override
    public List<Coupon> findAll() {
        return couponRepository.findAll();
    }

    @Override
    public int incrementCurrentUses(String id) {
        return couponRepository.incrementCurrentUses(id);
    }
}
