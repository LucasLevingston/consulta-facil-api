package com.saudefacil.application.service.coupon;

import com.saudefacil.api.dto.billing.coupon.CouponUsageResponseDTO;
import com.saudefacil.application.port.in.coupon.GetCouponUsagesByCouponIdUseCase;
import com.saudefacil.domain.port.out.coupon.CouponUsageRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GetCouponUsagesByCouponIdService implements GetCouponUsagesByCouponIdUseCase {

    private final CouponUsageRepositoryPort couponUsageRepository;
    private final CouponUsageMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<CouponUsageResponseDTO> execute(String couponId) {
        return couponUsageRepository.findByCouponId(couponId).stream()
                .map(mapper::toDTO)
                .collect(Collectors.toList());
    }
}
