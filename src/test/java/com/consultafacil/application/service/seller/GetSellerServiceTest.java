package com.consultafacil.application.service.seller;

import com.consultafacil.api.dto.seller.SellerResponseDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Seller;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.SellerStatus;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.seller.SellerRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetSellerServiceTest {

    @Mock
    SellerRepositoryPort sellerRepository;

    @Mock
    SellerMetricsMapper mapper;

    GetSellerService service;
    User user;
    Seller seller;
    SellerResponseDTO sellerDto;

    @BeforeEach
    void setUp() {
        service = new GetSellerService(
                sellerRepository,
                mapper
        );

        user = User.builder()
                .id("user-seller")
                .name("João Silva")
                .email("joao@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        seller = Seller.builder()
                .id("seller-1")
                .user(user)
                .slug("joao-silva")
                .commissionRate(new BigDecimal("10.00"))
                .status(SellerStatus.ACTIVE)
                .pixKey("12345678901234567890123")
                .notes("Test notes")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        sellerDto = SellerResponseDTO.builder()
                .id("seller-1")
                .userId("user-seller")
                .userName("João Silva")
                .userEmail("joao@example.com")
                .slug("joao-silva")
                .commissionRate(new BigDecimal("10.00"))
                .status(SellerStatus.ACTIVE)
                .totalSales(5L)
                .totalCommission(new BigDecimal("100.00"))
                .pendingCommission(new BigDecimal("50.00"))
                .build();
    }

    @Test
    void execute_validSellerId_returnsSellerResponseDTOWithMetrics() {
        when(sellerRepository.findById("seller-1")).thenReturn(Optional.of(seller));
        when(mapper.toDTOWithMetrics(seller)).thenReturn(sellerDto);

        SellerResponseDTO result = service.execute("seller-1");

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("seller-1");
        assertThat(result.getUserName()).isEqualTo("João Silva");
        assertThat(result.getUserEmail()).isEqualTo("joao@example.com");
        assertThat(result.getSlug()).isEqualTo("joao-silva");
        assertThat(result.getCommissionRate()).isEqualTo(new BigDecimal("10.00"));
        assertThat(result.getTotalSales()).isEqualTo(5);
        assertThat(result.getTotalCommission()).isEqualTo(new BigDecimal("100.00"));
        assertThat(result.getPendingCommission()).isEqualTo(new BigDecimal("50.00"));

        verify(sellerRepository).findById("seller-1");
        verify(mapper).toDTOWithMetrics(seller);
    }

    @Test
    void execute_sellerNotFound_throwsResourceNotFoundException() {
        when(sellerRepository.findById("unknown-seller")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown-seller"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Seller");

        verify(sellerRepository).findById("unknown-seller");
    }

    @Test
    void execute_sellerIdNull_throwsResourceNotFoundException() {
        when(sellerRepository.findById(null)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(null))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Seller");

        verify(sellerRepository).findById(null);
    }

    @Test
    void execute_inactiveSeller_returnsSellerDTOWithMetrics() {
        Seller inactiveSeller = Seller.builder()
                .id("seller-2")
                .user(user)
                .slug("joao-silva")
                .commissionRate(new BigDecimal("5.00"))
                .status(SellerStatus.INACTIVE)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        SellerResponseDTO inactiveDTo = SellerResponseDTO.builder()
                .id("seller-2")
                .userId("user-seller")
                .userName("João Silva")
                .userEmail("joao@example.com")
                .slug("joao-silva")
                .commissionRate(new BigDecimal("5.00"))
                .status(SellerStatus.INACTIVE)
                .totalSales(0L)
                .totalCommission(BigDecimal.ZERO)
                .pendingCommission(BigDecimal.ZERO)
                .build();

        when(sellerRepository.findById("seller-2")).thenReturn(Optional.of(inactiveSeller));
        when(mapper.toDTOWithMetrics(inactiveSeller)).thenReturn(inactiveDTo);

        SellerResponseDTO result = service.execute("seller-2");

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("seller-2");
        assertThat(result.getStatus()).isEqualTo(SellerStatus.INACTIVE);
        assertThat(result.getTotalSales()).isEqualTo(0);

        verify(sellerRepository).findById("seller-2");
        verify(mapper).toDTOWithMetrics(inactiveSeller);
    }

    @Test
    void execute_sellerWithHighCommission_returnsCorrectMetrics() {
        SellerResponseDTO highCommissionDto = SellerResponseDTO.builder()
                .id("seller-1")
                .userId("user-seller")
                .userName("João Silva")
                .userEmail("joao@example.com")
                .slug("joao-silva")
                .commissionRate(new BigDecimal("10.00"))
                .status(SellerStatus.ACTIVE)
                .totalSales(100L)
                .totalCommission(new BigDecimal("5000.00"))
                .pendingCommission(new BigDecimal("2000.00"))
                .build();

        when(sellerRepository.findById("seller-1")).thenReturn(Optional.of(seller));
        when(mapper.toDTOWithMetrics(seller)).thenReturn(highCommissionDto);

        SellerResponseDTO result = service.execute("seller-1");

        assertThat(result.getTotalSales()).isEqualTo(100);
        assertThat(result.getTotalCommission()).isEqualTo(new BigDecimal("5000.00"));
        assertThat(result.getPendingCommission()).isEqualTo(new BigDecimal("2000.00"));

        verify(sellerRepository).findById("seller-1");
        verify(mapper).toDTOWithMetrics(seller);
    }
}
