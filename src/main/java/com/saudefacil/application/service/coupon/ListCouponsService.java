package com.saudefacil.application.service.coupon;

import com.saudefacil.api.dto.coupon.CouponResponseDTO;
import com.saudefacil.application.port.in.coupon.ListCouponsUseCase;
import com.saudefacil.domain.port.out.coupon.CouponRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ListCouponsService implements ListCouponsUseCase {

    private final CouponRepositoryPort couponRepository;
    private final CouponMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<CouponResponseDTO> execute() {
        return couponRepository.findAll().stream()
                .map(mapper::toDTO)
                .collect(Collectors.toList());
    }
}
