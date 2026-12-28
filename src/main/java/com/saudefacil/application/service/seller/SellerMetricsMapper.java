package com.saudefacil.application.service.seller;

import com.saudefacil.api.dto.seller.SellerResponseDTO;
import com.saudefacil.domain.entity.Seller;
import com.saudefacil.domain.enums.SellerSaleStatus;
import com.saudefacil.domain.port.out.seller.SellerSaleRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SellerMetricsMapper {

    private final SellerSaleRepositoryPort sellerSaleRepository;
    private final SellerMapper mapper;

    public SellerResponseDTO toDTOWithMetrics(Seller seller) {
        SellerResponseDTO dto = mapper.toDTO(seller);
        dto.setTotalSales(sellerSaleRepository.countBySellerId(seller.getId()));
        dto.setTotalCommission(
                sellerSaleRepository.sumCommissionBySeller(seller.getId(), SellerSaleStatus.PENDING)
                        .add(sellerSaleRepository.sumCommissionBySeller(seller.getId(), SellerSaleStatus.PAID)));
        dto.setPendingCommission(sellerSaleRepository.sumCommissionBySeller(seller.getId(), SellerSaleStatus.PENDING));
        return dto;
    }
}
