package com.saudefacil.application.service.seller;

import com.saudefacil.api.dto.seller.SellerSaleResponseDTO;
import com.saudefacil.application.port.in.seller.UpdateSellerCommissionStatusUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.SellerSale;
import com.saudefacil.domain.enums.SellerSaleStatus;
import com.saudefacil.domain.port.out.seller.SellerSaleRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class UpdateSellerCommissionStatusService implements UpdateSellerCommissionStatusUseCase {

    private final SellerSaleRepositoryPort sellerSaleRepository;
    private final SellerSaleMapper mapper;

    @Override
    @Transactional
    public SellerSaleResponseDTO execute(String saleId, SellerSaleStatus status) {
        SellerSale sale = sellerSaleRepository.findById(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("SellerSale", saleId));

        sale.setStatus(status);
        if (status == SellerSaleStatus.PAID) {
            sale.setPaidAt(LocalDateTime.now());
        } else if (status == SellerSaleStatus.REVERSED) {
            sale.setPaidAt(null);
        }

        sale = sellerSaleRepository.save(sale);
        log.info("[Seller] Sale {} status updated to {} for sellerId={}", saleId, status, sale.getSeller().getId());
        return mapper.toDTO(sale);
    }
}
