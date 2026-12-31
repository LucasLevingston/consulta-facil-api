package com.saudefacil.adapter.out.persistence.analytics;

import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.repository.analytics.UserAnalyticsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.repository.Query;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAnalyticsRepositoryAdapterTest {

    @Mock UserAnalyticsRepository repository;

    UserAnalyticsRepositoryAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new UserAnalyticsRepositoryAdapter(repository);
    }

    @Test
    void count_countsOnlyActiveAccounts() {
        when(repository.countActive()).thenReturn(7L);

        assertThat(adapter.count()).isEqualTo(7L);
        verify(repository, never()).count();
    }

    @Test
    void countByRole_countsOnlyActiveAccounts() {
        when(repository.countByRoleAndDeletedAtIsNull(UserRole.PATIENT)).thenReturn(4L);

        assertThat(adapter.countByRole(UserRole.PATIENT)).isEqualTo(4L);
    }

    @Test
    void everyUserCountQuery_leavesOutSoftDeletedAccounts() throws NoSuchMethodException {
        String[] queried = {"countActive", "countNewSince", "growthByMonth", "groupByRole"};
        for (String name : queried) {
            Method method = findQueried(name);
            String jpql = method.getAnnotation(Query.class).value();
            assertThat(jpql).as("%s must filter deletedAt", name).contains("u.deletedAt IS NULL");
        }
    }

    private static Method findQueried(String name) throws NoSuchMethodException {
        for (Method m : UserAnalyticsRepository.class.getDeclaredMethods()) {
            if (m.getName().equals(name)) {
                return m;
            }
        }
        throw new NoSuchMethodException(name);
    }
}
