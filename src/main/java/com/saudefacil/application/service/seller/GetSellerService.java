package com.saudefacil.application.service.seller;

import com.saudefacil.api.dto.seller.SellerResponseDTO;
import com.saudefacil.application.port.in.seller.GetSellerUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Seller;
import com.saudefacil.domain.port.out.seller.SellerRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetSellerService implements GetSellerUseCase {

    private final SellerRepositoryPort sellerRepository;
    private final SellerMetricsMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public SellerResponseDTO execute(String sellerId) {
        Seller seller = findSellerById(sellerId);
        return mapper.toDTOWithMetrics(seller);
    }

    private Seller findSellerById(String sellerId) {
        return sellerRepository.findById(sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller", sellerId));
    }
}
