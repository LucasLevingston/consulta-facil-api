package com.saudefacil.application.service.analytics;

import com.saudefacil.api.dto.analytics.BreakdownDTO;
import com.saudefacil.api.dto.analytics.KpiDTO;
import com.saudefacil.api.dto.analytics.SubscriptionAnalyticsDTO;
import com.saudefacil.application.port.in.analytics.SubscriptionAnalyticsUseCase;
import com.saudefacil.domain.enums.AnalyticsPeriod;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.analytics.SubscriptionAnalyticsPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SubscriptionAnalyticsService implements SubscriptionAnalyticsUseCase {

    private final SubscriptionAnalyticsPort repo;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public SubscriptionAnalyticsDTO getSubscriptionAnalytics(AnalyticsPeriod period) {
        LocalDateTime since = period.startFrom(LocalDateTime.now(clock));

        long total = repo.countSince(since);
        long active = repo.countByStatusSince(SubscriptionStatus.ACTIVE, since);
        long cancelled = repo.countByStatusSince(SubscriptionStatus.CANCELLED, since);
        long expired = repo.countByStatusSince(SubscriptionStatus.EXPIRED, since);
        long pending = repo.countByStatusSince(SubscriptionStatus.PENDING, since);

        List<KpiDTO> kpis = List.of(
                KpiDTO.count("Total de Assinaturas", total),
                KpiDTO.count("Ativas", active),
                KpiDTO.count("Canceladas", cancelled),
                KpiDTO.count("Expiradas", expired),
                KpiDTO.count("Pendentes", pending)
        );

        List<BreakdownDTO> statusBreakdown = BreakdownDTO.from(repo.groupByStatusSince(since));
        List<BreakdownDTO> planBreakdown = BreakdownDTO.from(repo.groupByPlanSince(since));

        return new SubscriptionAnalyticsDTO(kpis, statusBreakdown, planBreakdown);
    }
}
