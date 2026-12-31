package com.saudefacil.application.service.coupon;

import com.saudefacil.api.dto.coupon.CouponResponseDTO;
import com.saudefacil.api.dto.coupon.UpdateCouponDTO;
import com.saudefacil.application.port.in.coupon.UpdateCouponUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Coupon;
import com.saudefacil.domain.port.out.coupon.CouponRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateCouponService implements UpdateCouponUseCase {

    private final CouponRepositoryPort couponRepository;
    private final CouponMapper mapper;

    @Override
    @Transactional
    public CouponResponseDTO execute(String id, UpdateCouponDTO dto) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", id));

        if (dto.getDescription() != null) coupon.setDescription(dto.getDescription());
        if (dto.getStatus() != null) coupon.setStatus(dto.getStatus());
        // Absent keeps the stored date; an explicit null clears it.
        if (dto.isExpiresAtProvided()) coupon.setExpiresAt(dto.getExpiresAt());
        if (dto.getMaxUses() != null) coupon.setMaxUses(dto.getMaxUses());

        return mapper.toDTO(couponRepository.save(coupon));
    }
}
