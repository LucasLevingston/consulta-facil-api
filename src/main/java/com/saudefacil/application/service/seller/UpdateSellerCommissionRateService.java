package com.saudefacil.application.service.seller;

import com.saudefacil.api.dto.seller.SellerResponseDTO;
import com.saudefacil.application.port.in.seller.UpdateSellerCommissionRateUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Seller;
import com.saudefacil.domain.port.out.seller.SellerRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class UpdateSellerCommissionRateService implements UpdateSellerCommissionRateUseCase {

    private final SellerRepositoryPort sellerRepository;
    private final SellerMetricsMapper mapper;

    @Override
    @Transactional
    public SellerResponseDTO execute(String sellerId, BigDecimal commissionRate) {
        Seller seller = findSellerById(sellerId);
        seller.setCommissionRate(commissionRate);
        seller = sellerRepository.save(seller);
        log.info("[Seller] Updated commission rate for sellerId={} to {}%", sellerId, commissionRate);
        return mapper.toDTOWithMetrics(seller);
    }

    private Seller findSellerById(String sellerId) {
        return sellerRepository.findById(sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller", sellerId));
    }
}
