package com.saudefacil.application.service.coupon;

import com.saudefacil.api.dto.billing.coupon.CouponUsageResponseDTO;
import com.saudefacil.application.port.in.coupon.GetAllCouponUsagesUseCase;
import com.saudefacil.domain.port.out.coupon.CouponUsageRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GetAllCouponUsagesService implements GetAllCouponUsagesUseCase {

    private final CouponUsageRepositoryPort couponUsageRepository;
    private final CouponUsageMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<CouponUsageResponseDTO> execute() {
        return couponUsageRepository.findAll().stream()
                .map(mapper::toDTO)
                .collect(Collectors.toList());
    }
}
