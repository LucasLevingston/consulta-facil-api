package com.consultafacil.adapter.out.persistence.seller;

import com.consultafacil.domain.entity.Seller;
import com.consultafacil.domain.entity.SellerSale;
import com.consultafacil.domain.entity.Subscription;
import com.consultafacil.domain.enums.SellerSaleStatus;
import com.consultafacil.domain.repository.seller.SellerSaleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SellerSaleRepositoryAdapterTest {

    @Mock
    SellerSaleRepository repository;

    SellerSaleRepositoryAdapter adapter;

    SellerSale sale;

    @BeforeEach
    void setUp() {
        adapter = new SellerSaleRepositoryAdapter(repository);

        sale = SellerSale.builder()
                .id("sale-1")
                .grossAmount(new BigDecimal("149.90"))
                .commissionAmount(new BigDecimal("29.98"))
                .monthReference(LocalDate.of(2026, 1, 1))
                .status(SellerSaleStatus.PENDING)
                .build();
    }

    @Test
    void save_delegatesToRepository() {
        when(repository.save(sale)).thenReturn(sale);

        SellerSale result = adapter.save(sale);

        assertThat(result).isSameAs(sale);
        verify(repository).save(sale);
    }

    @Test
    void findById_found_returnsPresent() {
        when(repository.findById("sale-1")).thenReturn(Optional.of(sale));

        Optional<SellerSale> result = adapter.findById("sale-1");

        assertThat(result).isPresent().contains(sale);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        Optional<SellerSale> result = adapter.findById("missing");

        assertThat(result).isEmpty();
    }

    @Test
    void findBySubscriptionId_found_returnsPresent() {
        when(repository.findBySubscriptionId("sub-1")).thenReturn(Optional.of(sale));

        Optional<SellerSale> result = adapter.findBySubscriptionId("sub-1");

        assertThat(result).isPresent().contains(sale);
    }

    @Test
    void findBySubscriptionId_notFound_returnsEmpty() {
        when(repository.findBySubscriptionId("sub-missing")).thenReturn(Optional.empty());

        Optional<SellerSale> result = adapter.findBySubscriptionId("sub-missing");

        assertThat(result).isEmpty();
    }

    @Test
    void findBySellerIdOrderByCreatedAtDesc_returnsList() {
        when(repository.findBySellerIdOrderByCreatedAtDesc("seller-1")).thenReturn(List.of(sale));

        List<SellerSale> result = adapter.findBySellerIdOrderByCreatedAtDesc("seller-1");

        assertThat(result).containsExactly(sale);
        verify(repository).findBySellerIdOrderByCreatedAtDesc("seller-1");
    }

    @Test
    void findBySellerIdOrderByCreatedAtDesc_emptyList_returnsEmpty() {
        when(repository.findBySellerIdOrderByCreatedAtDesc("seller-none")).thenReturn(List.of());

        List<SellerSale> result = adapter.findBySellerIdOrderByCreatedAtDesc("seller-none");

        assertThat(result).isEmpty();
    }

    @Test
    void findBySellerIdAndMonthReference_returnsList() {
        LocalDate month = LocalDate.of(2026, 1, 1);
        when(repository.findBySellerIdAndMonthReference("seller-1", month)).thenReturn(List.of(sale));

        List<SellerSale> result = adapter.findBySellerIdAndMonthReference("seller-1", month);

        assertThat(result).containsExactly(sale);
    }

    @Test
    void findByMonthReference_returnsList() {
        LocalDate month = LocalDate.of(2026, 1, 1);
        when(repository.findByMonthReference(month)).thenReturn(List.of(sale));

        List<SellerSale> result = adapter.findByMonthReference(month);

        assertThat(result).containsExactly(sale);
        verify(repository).findByMonthReference(month);
    }

    @Test
    void findByMonthReference_noSales_returnsEmpty() {
        LocalDate month = LocalDate.of(2025, 12, 1);
        when(repository.findByMonthReference(month)).thenReturn(List.of());

        List<SellerSale> result = adapter.findByMonthReference(month);

        assertThat(result).isEmpty();
    }

    @Test
    void sumCommissionBySeller_returnsSumFromRepository() {
        when(repository.sumCommissionBySeller("seller-1", SellerSaleStatus.PENDING))
                .thenReturn(new BigDecimal("59.96"));

        BigDecimal result = adapter.sumCommissionBySeller("seller-1", SellerSaleStatus.PENDING);

        assertThat(result).isEqualByComparingTo("59.96");
    }

    @Test
    void sumCommissionBySeller_noMatches_returnsZero() {
        when(repository.sumCommissionBySeller("seller-none", SellerSaleStatus.PAID))
                .thenReturn(BigDecimal.ZERO);

        BigDecimal result = adapter.sumCommissionBySeller("seller-none", SellerSaleStatus.PAID);

        assertThat(result).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void countBySellerId_returnsCountFromRepository() {
        when(repository.countBySellerId("seller-1")).thenReturn(5L);

        long result = adapter.countBySellerId("seller-1");

        assertThat(result).isEqualTo(5L);
    }

    @Test
    void countBySellerId_noSales_returnsZero() {
        when(repository.countBySellerId("seller-new")).thenReturn(0L);

        long result = adapter.countBySellerId("seller-new");

        assertThat(result).isZero();
    }
}
