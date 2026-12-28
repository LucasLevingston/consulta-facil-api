package com.saudefacil.application.service.seller;

import com.saudefacil.api.dto.seller.SellerResponseDTO;
import com.saudefacil.application.port.in.seller.DeactivateSellerUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Seller;
import com.saudefacil.domain.enums.SellerStatus;
import com.saudefacil.domain.port.out.seller.SellerRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeactivateSellerService implements DeactivateSellerUseCase {

    private final SellerRepositoryPort sellerRepository;
    private final SellerMapper mapper;

    @Override
    @Transactional
    public SellerResponseDTO execute(String sellerId) {
        Seller seller = findSellerById(sellerId);
        seller.setStatus(SellerStatus.INACTIVE);
        seller = sellerRepository.save(seller);
        log.info("[Seller] Deactivated sellerId={}", sellerId);
        return mapper.toDTO(seller);
    }

    private Seller findSellerById(String sellerId) {
        return sellerRepository.findById(sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller", sellerId));
    }
}
