package com.saudefacil.adapter.out.persistence.analytics;

import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.analytics.UserAnalyticsPort;
import com.saudefacil.domain.repository.analytics.UserAnalyticsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class UserAnalyticsRepositoryAdapter implements UserAnalyticsPort {

    private final UserAnalyticsRepository userAnalyticsRepository;

    @Override
    public long count() {
        return userAnalyticsRepository.countActive();
    }

    @Override
    public long countByRole(UserRole role) {
        return userAnalyticsRepository.countByRoleAndDeletedAtIsNull(role);
    }

    @Override
    public long countNewSince(LocalDateTime since) {
        return userAnalyticsRepository.countNewSince(since);
    }

    @Override
    public List<Object[]> growthByMonth(LocalDateTime since) {
        return userAnalyticsRepository.growthByMonth(since);
    }

    @Override
    public List<Object[]> groupByRole() {
        return userAnalyticsRepository.groupByRole();
    }
}
