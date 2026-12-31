package com.saudefacil.api.controller;

import com.saudefacil.api.dto.analytics.AppointmentAnalyticsDTO;
import com.saudefacil.api.dto.analytics.FinancialAnalyticsDTO;
import com.saudefacil.api.dto.analytics.ReferralAnalyticsDTO;
import com.saudefacil.api.dto.analytics.SubscriptionAnalyticsDTO;
import com.saudefacil.api.dto.analytics.UserAnalyticsDTO;
import com.saudefacil.application.port.in.analytics.AppointmentAnalyticsUseCase;
import com.saudefacil.application.port.in.analytics.FinancialAnalyticsUseCase;
import com.saudefacil.application.port.in.analytics.ReferralAnalyticsUseCase;
import com.saudefacil.application.port.in.analytics.SubscriptionAnalyticsUseCase;
import com.saudefacil.application.port.in.analytics.UserAnalyticsUseCase;
import com.saudefacil.domain.enums.AnalyticsPeriod;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final FinancialAnalyticsUseCase financialAnalyticsUseCase;
    private final UserAnalyticsUseCase userAnalyticsUseCase;
    private final AppointmentAnalyticsUseCase appointmentAnalyticsUseCase;
    private final ReferralAnalyticsUseCase referralAnalyticsUseCase;
    private final SubscriptionAnalyticsUseCase subscriptionAnalyticsUseCase;

    @GetMapping("/financial")
    @PreAuthorize("@adminPolicy.canViewAnalytics(authentication)")
    public ResponseEntity<FinancialAnalyticsDTO> financial(
            @RequestParam(required = false) String period) {
        return ResponseEntity.ok(financialAnalyticsUseCase.getFinancialAnalytics(window(period)));
    }

    @GetMapping("/users")
    @PreAuthorize("@adminPolicy.canViewAnalytics(authentication)")
    public ResponseEntity<UserAnalyticsDTO> users(
            @RequestParam(required = false) String period) {
        return ResponseEntity.ok(userAnalyticsUseCase.getUserAnalytics(window(period)));
    }

    @GetMapping("/appointments")
    @PreAuthorize("@adminPolicy.canViewAnalytics(authentication)")
    public ResponseEntity<AppointmentAnalyticsDTO> appointments(
            @RequestParam(required = false) String period) {
        return ResponseEntity.ok(appointmentAnalyticsUseCase.getAppointmentAnalytics(window(period)));
    }

    @GetMapping("/referrals")
    @PreAuthorize("@adminPolicy.canViewAnalytics(authentication)")
    public ResponseEntity<ReferralAnalyticsDTO> referrals(
            @RequestParam(required = false) String period) {
        return ResponseEntity.ok(referralAnalyticsUseCase.getReferralAnalytics(window(period)));
    }

    @GetMapping("/subscriptions")
    @PreAuthorize("@adminPolicy.canViewAnalytics(authentication)")
    public ResponseEntity<SubscriptionAnalyticsDTO> subscriptions(
            @RequestParam(required = false) String period) {
        return ResponseEntity.ok(subscriptionAnalyticsUseCase.getSubscriptionAnalytics(window(period)));
    }

    private AnalyticsPeriod window(String code) {
        return AnalyticsPeriod.fromCode(code).orElse(AnalyticsPeriod.LAST_12_MONTHS);
    }
}
