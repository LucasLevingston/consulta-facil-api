package com.consultafacil.application.service.subscription;

import com.consultafacil.api.dto.subscription.AdminSubscriptionResponseDTO;
import com.consultafacil.domain.entity.Plan;
import com.consultafacil.domain.entity.Subscription;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.SubscriptionPlan;
import com.consultafacil.domain.enums.SubscriptionStatus;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.plan.PlanRepositoryPort;
import com.consultafacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class ListAdminSubscriptionsServiceTest {

    @Mock
    private SubscriptionRepositoryPort subscriptionRepository;

    @Mock
    private PlanRepositoryPort planRepository;

    private ListAdminSubscriptionsService listAdminSubscriptionsService;

    @BeforeEach
    void setUp() {
        listAdminSubscriptionsService = new ListAdminSubscriptionsService(subscriptionRepository, planRepository);
    }

    @Test
    void execute_returnsAllSubscriptionsAsDTOs() {
        User user1 = User.builder()
                .id("u1")
                .email("user1@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();
        User user2 = User.builder()
                .id("u2")
                .email("user2@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        Subscription sub1 = Subscription.builder()
                .id("sub1")
                .user(user1)
                .planId("plan1")
                .plan(SubscriptionPlan.PROFESSIONAL)
                .status(SubscriptionStatus.ACTIVE)
                .cancelAtPeriodEnd(false)
                .createdAt(LocalDateTime.now())
                .build();

        Subscription sub2 = Subscription.builder()
                .id("sub2")
                .user(user2)
                .planId("plan1")
                .plan(SubscriptionPlan.PROFESSIONAL)
                .status(SubscriptionStatus.ACTIVE)
                .cancelAtPeriodEnd(false)
                .createdAt(LocalDateTime.now())
                .build();

        Plan plan = Plan.builder()
                .id("plan1")
                .slug("professional")
                .name("Professional Plan")
                .build();

        org.mockito.Mockito.when(subscriptionRepository.findAll()).thenReturn(List.of(sub1, sub2));
        org.mockito.Mockito.when(planRepository.findAll()).thenReturn(List.of(plan));

        List<AdminSubscriptionResponseDTO> result = listAdminSubscriptionsService.execute();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo("sub1");
        assertThat(result.get(0).getUserEmail()).isEqualTo("user1@example.com");
        assertThat(result.get(0).getPlanName()).isEqualTo("Professional Plan");
        assertThat(result.get(1).getId()).isEqualTo("sub2");
        assertThat(result.get(1).getUserEmail()).isEqualTo("user2@example.com");
        assertThat(result.get(1).getPlanName()).isEqualTo("Professional Plan");
    }

    @Test
    void execute_emptySubscriptions_returnsEmptyList() {
        org.mockito.Mockito.when(subscriptionRepository.findAll()).thenReturn(List.of());
        org.mockito.Mockito.when(planRepository.findAll()).thenReturn(List.of());

        List<AdminSubscriptionResponseDTO> result = listAdminSubscriptionsService.execute();

        assertThat(result).isEmpty();
    }

    @Test
    void execute_planNameFromPlanId_fallsBackToPlanSlug() {
        User user = User.builder()
                .id("u1")
                .email("user@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        Subscription sub = Subscription.builder()
                .id("sub1")
                .user(user)
                .planId("professional")
                .plan(SubscriptionPlan.PROFESSIONAL)
                .status(SubscriptionStatus.ACTIVE)
                .cancelAtPeriodEnd(false)
                .createdAt(LocalDateTime.now())
                .build();

        Plan plan = Plan.builder()
                .id("plan-id-123")
                .slug("professional")
                .name("Professional Plan")
                .build();

        org.mockito.Mockito.when(subscriptionRepository.findAll()).thenReturn(List.of(sub));
        org.mockito.Mockito.when(planRepository.findAll()).thenReturn(List.of(plan));

        List<AdminSubscriptionResponseDTO> result = listAdminSubscriptionsService.execute();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getPlanName()).isEqualTo("Professional Plan");
    }

    @Test
    void execute_withTrialDaysRemaining_calculatesCorrectly() {
        User user = User.builder()
                .id("u1")
                .email("user@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        LocalDateTime futureDate = LocalDateTime.now().plusDays(10);
        Subscription sub = Subscription.builder()
                .id("sub1")
                .user(user)
                .planId("plan1")
                .plan(SubscriptionPlan.PROFESSIONAL)
                .status(SubscriptionStatus.ACTIVE)
                .trialEndsAt(futureDate)
                .cancelAtPeriodEnd(false)
                .createdAt(LocalDateTime.now())
                .build();

        Plan plan = Plan.builder()
                .id("plan1")
                .slug("professional")
                .name("Professional Plan")
                .build();

        org.mockito.Mockito.when(subscriptionRepository.findAll()).thenReturn(List.of(sub));
        org.mockito.Mockito.when(planRepository.findAll()).thenReturn(List.of(plan));

        List<AdminSubscriptionResponseDTO> result = listAdminSubscriptionsService.execute();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTrialDaysRemaining()).isNotNull();
        assertThat(result.get(0).getTrialDaysRemaining()).isPositive();
    }

    @Test
    void execute_withExpiredTrial_trialsRemainingIsNull() {
        User user = User.builder()
                .id("u1")
                .email("user@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        LocalDateTime pastDate = LocalDateTime.now().minusDays(5);
        Subscription sub = Subscription.builder()
                .id("sub1")
                .user(user)
                .planId("plan1")
                .plan(SubscriptionPlan.PROFESSIONAL)
                .status(SubscriptionStatus.ACTIVE)
                .trialEndsAt(pastDate)
                .cancelAtPeriodEnd(false)
                .createdAt(LocalDateTime.now())
                .build();

        Plan plan = Plan.builder()
                .id("plan1")
                .slug("professional")
                .name("Professional Plan")
                .build();

        org.mockito.Mockito.when(subscriptionRepository.findAll()).thenReturn(List.of(sub));
        org.mockito.Mockito.when(planRepository.findAll()).thenReturn(List.of(plan));

        List<AdminSubscriptionResponseDTO> result = listAdminSubscriptionsService.execute();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTrialDaysRemaining()).isNull();
    }

    @Test
    void execute_withNullUser_ownerTypeDefaultsToProfessional() {
        Subscription sub = Subscription.builder()
                .id("sub1")
                .user(null)
                .planId("plan1")
                .plan(SubscriptionPlan.PROFESSIONAL)
                .status(SubscriptionStatus.ACTIVE)
                .cancelAtPeriodEnd(false)
                .createdAt(LocalDateTime.now())
                .build();

        Plan plan = Plan.builder()
                .id("plan1")
                .slug("professional")
                .name("Professional Plan")
                .build();

        org.mockito.Mockito.when(subscriptionRepository.findAll()).thenReturn(List.of(sub));
        org.mockito.Mockito.when(planRepository.findAll()).thenReturn(List.of(plan));

        List<AdminSubscriptionResponseDTO> result = listAdminSubscriptionsService.execute();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getOwnerType()).isEqualTo("PROFESSIONAL");
        assertThat(result.get(0).getUserId()).isNull();
        assertThat(result.get(0).getUserEmail()).isNull();
    }

    @Test
    void execute_withUserButNoRole_ownerTypeDefaultsToProfessional() {
        User user = User.builder()
                .id("u1")
                .email("user@example.com")
                .role(null)
                .build();

        Subscription sub = Subscription.builder()
                .id("sub1")
                .user(user)
                .planId("plan1")
                .plan(SubscriptionPlan.PROFESSIONAL)
                .status(SubscriptionStatus.ACTIVE)
                .cancelAtPeriodEnd(false)
                .createdAt(LocalDateTime.now())
                .build();

        Plan plan = Plan.builder()
                .id("plan1")
                .slug("professional")
                .name("Professional Plan")
                .build();

        org.mockito.Mockito.when(subscriptionRepository.findAll()).thenReturn(List.of(sub));
        org.mockito.Mockito.when(planRepository.findAll()).thenReturn(List.of(plan));

        List<AdminSubscriptionResponseDTO> result = listAdminSubscriptionsService.execute();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getOwnerType()).isEqualTo("PROFESSIONAL");
    }

    @Test
    void execute_planNotInMaps_fallsBackToEnumName() {
        User user = User.builder()
                .id("u1")
                .email("user@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        Subscription sub = Subscription.builder()
                .id("sub1")
                .user(user)
                .planId("unknown-plan")
                .plan(SubscriptionPlan.PROFESSIONAL)
                .status(SubscriptionStatus.ACTIVE)
                .cancelAtPeriodEnd(false)
                .createdAt(LocalDateTime.now())
                .build();

        Plan plan = Plan.builder()
                .id("plan1")
                .slug("professional")
                .name("Professional Plan")
                .build();

        org.mockito.Mockito.when(subscriptionRepository.findAll()).thenReturn(List.of(sub));
        org.mockito.Mockito.when(planRepository.findAll()).thenReturn(List.of(plan));

        List<AdminSubscriptionResponseDTO> result = listAdminSubscriptionsService.execute();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getPlanName()).isEqualTo("PROFESSIONAL");
    }
}
