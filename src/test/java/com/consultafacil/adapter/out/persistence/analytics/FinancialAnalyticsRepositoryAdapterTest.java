package com.consultafacil.adapter.out.persistence.analytics;

import com.consultafacil.domain.enums.BillingPaymentStatus;
import com.consultafacil.domain.repository.analytics.FinancialAnalyticsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinancialAnalyticsRepositoryAdapterTest {

    @Mock
    FinancialAnalyticsRepository repository;

    FinancialAnalyticsRepositoryAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new FinancialAnalyticsRepositoryAdapter(repository);
    }

    @Test
    void sumAmountByStatus_delegatesToRepository() {
        when(repository.sumAmountByStatus(BillingPaymentStatus.PAID))
                .thenReturn(new BigDecimal("1500.00"));

        BigDecimal result = adapter.sumAmountByStatus(BillingPaymentStatus.PAID);

        assertThat(result).isEqualByComparingTo("1500.00");
        verify(repository).sumAmountByStatus(BillingPaymentStatus.PAID);
    }

    @Test
    void sumAmountByStatus_noData_returnsNull() {
        when(repository.sumAmountByStatus(BillingPaymentStatus.PENDING)).thenReturn(null);

        BigDecimal result = adapter.sumAmountByStatus(BillingPaymentStatus.PENDING);

        assertThat(result).isNull();
    }

    @Test
    void sumNetAmountByStatus_delegatesToRepository() {
        when(repository.sumNetAmountByStatus(BillingPaymentStatus.PAID))
                .thenReturn(new BigDecimal("1350.00"));

        BigDecimal result = adapter.sumNetAmountByStatus(BillingPaymentStatus.PAID);

        assertThat(result).isEqualByComparingTo("1350.00");
        verify(repository).sumNetAmountByStatus(BillingPaymentStatus.PAID);
    }

    @Test
    void sumNetAmountByStatus_failed_returnsZero() {
        when(repository.sumNetAmountByStatus(BillingPaymentStatus.FAILED))
                .thenReturn(BigDecimal.ZERO);

        BigDecimal result = adapter.sumNetAmountByStatus(BillingPaymentStatus.FAILED);

        assertThat(result).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void sumSystemFeeByStatus_delegatesToRepository() {
        when(repository.sumSystemFeeByStatus(BillingPaymentStatus.PAID))
                .thenReturn(new BigDecimal("150.00"));

        BigDecimal result = adapter.sumSystemFeeByStatus(BillingPaymentStatus.PAID);

        assertThat(result).isEqualByComparingTo("150.00");
        verify(repository).sumSystemFeeByStatus(BillingPaymentStatus.PAID);
    }

    @Test
    void sumSystemFeeByStatus_refunded_returnsZero() {
        when(repository.sumSystemFeeByStatus(BillingPaymentStatus.REFUNDED))
                .thenReturn(BigDecimal.ZERO);

        BigDecimal result = adapter.sumSystemFeeByStatus(BillingPaymentStatus.REFUNDED);

        assertThat(result).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void countByStatusParam_paid_returnsCount() {
        when(repository.countByStatusParam(BillingPaymentStatus.PAID)).thenReturn(42L);

        long result = adapter.countByStatusParam(BillingPaymentStatus.PAID);

        assertThat(result).isEqualTo(42L);
        verify(repository).countByStatusParam(BillingPaymentStatus.PAID);
    }

    @Test
    void countByStatusParam_noMatches_returnsZero() {
        when(repository.countByStatusParam(BillingPaymentStatus.CANCELED)).thenReturn(0L);

        long result = adapter.countByStatusParam(BillingPaymentStatus.CANCELED);

        assertThat(result).isZero();
    }

    @Test
    void revenueByMonth_delegatesToRepository() {
        LocalDateTime since = LocalDateTime.of(2026, 1, 1, 0, 0);
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{2026, 1, new BigDecimal("500.00")});
        when(repository.revenueByMonth(BillingPaymentStatus.PAID, since)).thenReturn(rows);

        List<Object[]> result = adapter.revenueByMonth(BillingPaymentStatus.PAID, since);

        assertThat(result).hasSize(1);
        assertThat(result.get(0)[0]).isEqualTo(2026);
        verify(repository).revenueByMonth(BillingPaymentStatus.PAID, since);
    }

    @Test
    void revenueByMonth_noData_returnsEmptyList() {
        LocalDateTime since = LocalDateTime.of(2026, 6, 1, 0, 0);
        when(repository.revenueByMonth(BillingPaymentStatus.PAID, since))
                .thenReturn(Collections.emptyList());

        List<Object[]> result = adapter.revenueByMonth(BillingPaymentStatus.PAID, since);

        assertThat(result).isEmpty();
    }

    @Test
    void groupByStatus_delegatesToRepository() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{BillingPaymentStatus.PAID, 10L});
        when(repository.groupByStatus()).thenReturn(rows);

        List<Object[]> result = adapter.groupByStatus();

        assertThat(result).hasSize(1);
        assertThat(result.get(0)[0]).isEqualTo(BillingPaymentStatus.PAID);
        verify(repository).groupByStatus();
    }

    @Test
    void groupByStatus_empty_returnsEmptyList() {
        when(repository.groupByStatus()).thenReturn(Collections.emptyList());

        List<Object[]> result = adapter.groupByStatus();

        assertThat(result).isEmpty();
    }

    @Test
    void groupByPaymentType_delegatesToRepository() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{"CREDIT_CARD", 5L});
        when(repository.groupByPaymentType(BillingPaymentStatus.PAID)).thenReturn(rows);

        List<Object[]> result = adapter.groupByPaymentType(BillingPaymentStatus.PAID);

        assertThat(result).hasSize(1);
        assertThat(result.get(0)[0]).isEqualTo("CREDIT_CARD");
        verify(repository).groupByPaymentType(BillingPaymentStatus.PAID);
    }

    @Test
    void groupByPaymentType_noData_returnsEmptyList() {
        when(repository.groupByPaymentType(BillingPaymentStatus.PENDING))
                .thenReturn(Collections.emptyList());

        List<Object[]> result = adapter.groupByPaymentType(BillingPaymentStatus.PENDING);

        assertThat(result).isEmpty();
    }
}
