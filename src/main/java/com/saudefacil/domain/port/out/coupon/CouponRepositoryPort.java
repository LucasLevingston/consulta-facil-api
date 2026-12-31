package com.saudefacil.domain.port.out.coupon;

import com.saudefacil.domain.entity.Coupon;

import java.util.List;
import java.util.Optional;

public interface CouponRepositoryPort {
    Coupon save(Coupon coupon);
    Optional<Coupon> findById(String id);
    Optional<Coupon> findByCodeIgnoreCase(String code);
    Optional<Coupon> findByCodeIgnoreCaseForUpdate(String code);
    Optional<Coupon> findByIdForUpdate(String id);
    List<Coupon> findAll();
    int incrementCurrentUses(String id);
}
