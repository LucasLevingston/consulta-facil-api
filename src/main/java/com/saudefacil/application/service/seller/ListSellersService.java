package com.saudefacil.application.service.seller;

import com.saudefacil.api.dto.seller.SellerResponseDTO;
import com.saudefacil.application.port.in.seller.ListSellersUseCase;
import com.saudefacil.domain.port.out.seller.SellerRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListSellersService implements ListSellersUseCase {

    private final SellerRepositoryPort sellerRepository;
    private final SellerMetricsMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<SellerResponseDTO> execute() {
        return sellerRepository.findAll().stream()
                .map(mapper::toDTOWithMetrics)
                .toList();
    }
}
