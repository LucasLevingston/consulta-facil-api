package com.saudefacil.application.service.analytics;

import com.saudefacil.api.dto.analytics.KpiDTO;
import com.saudefacil.api.dto.analytics.SubscriptionAnalyticsDTO;
import com.saudefacil.domain.enums.AnalyticsPeriod;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.analytics.SubscriptionAnalyticsPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionAnalyticsServiceTest {

    // 2026-06-15 12:00 UTC is 09:00 in America/Fortaleza.
    Clock clock = Clock.fixed(Instant.parse("2026-06-15T12:00:00Z"), ZoneId.of("America/Fortaleza"));

    @Mock SubscriptionAnalyticsPort repo;

    SubscriptionAnalyticsService service;

    @Test
    void execute_buildsKpisPerSubscriptionStatusInsideTheWindow() {
        service = new SubscriptionAnalyticsService(repo, clock);
        LocalDateTime since = LocalDateTime.of(2026, 5, 16, 9, 0);
        when(repo.countSince(since)).thenReturn(10L);
        when(repo.countByStatusSince(SubscriptionStatus.ACTIVE, since)).thenReturn(6L);
        when(repo.countByStatusSince(SubscriptionStatus.CANCELLED, since)).thenReturn(2L);
        when(repo.countByStatusSince(SubscriptionStatus.EXPIRED, since)).thenReturn(1L);
        when(repo.countByStatusSince(SubscriptionStatus.PENDING, since)).thenReturn(1L);
        when(repo.groupByStatusSince(since)).thenReturn(List.of());
        when(repo.groupByPlanSince(since)).thenReturn(List.of());

        SubscriptionAnalyticsDTO result = service.getSubscriptionAnalytics(AnalyticsPeriod.LAST_30_DAYS);

        assertThat(result.kpis()).extracting(KpiDTO::label)
                .containsExactly("Total de Assinaturas", "Ativas", "Canceladas", "Expiradas", "Pendentes");
        assertThat(result.kpis()).extracting(kpi -> kpi.value().longValue())
                .containsExactly(10L, 6L, 2L, 1L, 1L);
        assertThat(result.kpis()).allSatisfy(kpi -> assertThat(kpi.unit()).isEqualTo("count"));
    }

    @Test
    void execute_buildsStatusAndPlanBreakdownsFromTheWindow() {
        service = new SubscriptionAnalyticsService(repo, clock);
        LocalDateTime since = LocalDateTime.of(2026, 5, 16, 9, 0);
        when(repo.countSince(since)).thenReturn(10L);
        when(repo.countByStatusSince(any(SubscriptionStatus.class), any(LocalDateTime.class))).thenReturn(0L);
        when(repo.groupByStatusSince(since)).thenReturn(List.<Object[]>of(
                new Object[]{"ACTIVE", 6L},
                new Object[]{"CANCELLED", 4L}));
        when(repo.groupByPlanSince(since)).thenReturn(List.<Object[]>of(new Object[]{"Profissional", 10L}));

        SubscriptionAnalyticsDTO result = service.getSubscriptionAnalytics(AnalyticsPeriod.LAST_30_DAYS);

        assertThat(result.statusBreakdown()).extracting(b -> b.percentage().toPlainString())
                .containsExactly("60.0", "40.0");
        assertThat(result.planBreakdown()).singleElement().satisfies(b -> {
            assertThat(b.label()).isEqualTo("Profissional");
            assertThat(b.count()).isEqualTo(10L);
        });
    }

    @Test
    void execute_appliesThirtyDayWindowToEveryQuery() {
        service = new SubscriptionAnalyticsService(repo, clock);
        LocalDateTime since = LocalDateTime.of(2026, 5, 16, 9, 0);
        when(repo.countSince(any(LocalDateTime.class))).thenReturn(0L);
        when(repo.countByStatusSince(any(SubscriptionStatus.class), any(LocalDateTime.class))).thenReturn(0L);
        when(repo.groupByStatusSince(any(LocalDateTime.class))).thenReturn(List.of());
        when(repo.groupByPlanSince(any(LocalDateTime.class))).thenReturn(List.of());

        service.getSubscriptionAnalytics(AnalyticsPeriod.LAST_30_DAYS);

        verify(repo).countSince(since);
        verify(repo).countByStatusSince(SubscriptionStatus.ACTIVE, since);
        verify(repo).countByStatusSince(SubscriptionStatus.CANCELLED, since);
        verify(repo).countByStatusSince(SubscriptionStatus.EXPIRED, since);
        verify(repo).countByStatusSince(SubscriptionStatus.PENDING, since);
        verify(repo).groupByStatusSince(since);
        verify(repo).groupByPlanSince(since);
    }

    @Test
    void execute_usesTwelveMonthWindowWhenRequested() {
        service = new SubscriptionAnalyticsService(repo, clock);
        LocalDateTime since = LocalDateTime.of(2025, 6, 15, 9, 0);
        when(repo.countSince(any(LocalDateTime.class))).thenReturn(0L);
        when(repo.countByStatusSince(any(SubscriptionStatus.class), any(LocalDateTime.class))).thenReturn(0L);
        when(repo.groupByStatusSince(any(LocalDateTime.class))).thenReturn(List.of());
        when(repo.groupByPlanSince(any(LocalDateTime.class))).thenReturn(List.of());

        service.getSubscriptionAnalytics(AnalyticsPeriod.LAST_12_MONTHS);

        verify(repo).countSince(since);
        verify(repo).groupByPlanSince(since);
    }
}
