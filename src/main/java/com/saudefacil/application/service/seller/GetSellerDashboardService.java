package com.saudefacil.application.service.seller;

import com.saudefacil.api.dto.seller.SellerDashboardDTO;
import com.saudefacil.api.dto.seller.SellerSaleResponseDTO;
import com.saudefacil.application.port.in.seller.GetSellerDashboardUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Seller;
import com.saudefacil.domain.enums.SellerSaleStatus;
import com.saudefacil.domain.port.out.seller.SellerRepositoryPort;
import com.saudefacil.domain.port.out.seller.SellerSaleRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GetSellerDashboardService implements GetSellerDashboardUseCase {

    private final SellerRepositoryPort sellerRepository;
    private final SellerSaleRepositoryPort sellerSaleRepository;
    private final SellerSaleMapper saleMapper;
    private final SellerReferralLinkBuilder referralLinkBuilder;

    @Override
    @Transactional(readOnly = true)
    public SellerDashboardDTO execute(String userId) {
        Seller seller = sellerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller com userId", userId));

        List<SellerSaleResponseDTO> recentSales = sellerSaleRepository
                .findBySellerIdOrderByCreatedAtDesc(seller.getId()).stream()
                .limit(20)
                .map(saleMapper::toDTO)
                .toList();

        BigDecimal totalCommission = sellerSaleRepository.sumCommissionBySeller(seller.getId(), SellerSaleStatus.PENDING)
                .add(sellerSaleRepository.sumCommissionBySeller(seller.getId(), SellerSaleStatus.PAID));
        BigDecimal pendingCommission = sellerSaleRepository.sumCommissionBySeller(seller.getId(), SellerSaleStatus.PENDING);
        BigDecimal paidCommission = sellerSaleRepository.sumCommissionBySeller(seller.getId(), SellerSaleStatus.PAID);
        long totalSales = sellerSaleRepository.countBySellerId(seller.getId());

        return SellerDashboardDTO.builder()
                .sellerId(seller.getId())
                .slug(seller.getSlug())
                .referralLink(referralLinkBuilder.build(seller.getSlug()))
                .commissionRate(seller.getCommissionRate())
                .status(seller.getStatus())
                .pixKey(seller.getPixKey())
                .memberSince(seller.getCreatedAt())
                .totalSales(totalSales)
                .totalCommission(totalCommission)
                .pendingCommission(pendingCommission)
                .paidCommission(paidCommission)
                .recentSales(recentSales)
                .build();
    }
}
