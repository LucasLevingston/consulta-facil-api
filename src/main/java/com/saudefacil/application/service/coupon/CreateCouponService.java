package com.saudefacil.application.service.coupon;

import com.saudefacil.api.dto.coupon.CouponResponseDTO;
import com.saudefacil.api.dto.coupon.CreateCouponDTO;
import com.saudefacil.application.port.in.coupon.CreateCouponUseCase;
import com.saudefacil.domain.entity.Coupon;
import com.saudefacil.domain.enums.CouponStatus;
import com.saudefacil.domain.port.out.coupon.CouponRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateCouponService implements CreateCouponUseCase {

    private final CouponRepositoryPort couponRepository;
    private final CouponMapper mapper;

    @Override
    @Transactional
    public CouponResponseDTO execute(CreateCouponDTO dto, String adminUserId) {
        Coupon coupon = Coupon.builder()
                .code(dto.getCode().trim().toUpperCase())
                .description(dto.getDescription())
                .type(dto.getType())
                .value(dto.getValue())
                .maxUses(dto.getMaxUses())
                .maxUsesPerUser(dto.getMaxUsesPerUser() != null ? dto.getMaxUsesPerUser() : 1)
                .startsAt(dto.getStartsAt())
                .expiresAt(dto.getExpiresAt())
                .applicablePlanIds(dto.getApplicablePlanIds())
                .sellerId(dto.getSellerId())
                .status(CouponStatus.ACTIVE)
                .createdBy(adminUserId)
                .build();

        return mapper.toDTO(couponRepository.save(coupon));
    }
}
