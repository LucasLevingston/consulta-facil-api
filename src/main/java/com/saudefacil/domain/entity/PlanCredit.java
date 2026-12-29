package com.saudefacil.domain.entity;

import com.saudefacil.domain.enums.SubscriptionStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Unused paid value converted into time on another plan. {@code paidUntil} is the exact end of what the
 * value pays for; {@code accessUntil} is that moment rounded up to the next midnight, in the customer's favor.
 * Only the exact end is kept as value, so changing plans repeatedly does not accumulate the rounding.
 */
public record PlanCredit(BigDecimal value, LocalDateTime paidUntil, LocalDateTime accessUntil) {

    private static final long SECONDS_PER_DAY = 86_400;
    /** MercadoPago refuses a first charge more than 2 years ahead. */
    private static final int MAX_DEFERRAL_DAYS = 729;

    public static Optional<PlanCredit> of(Subscription subscription, BigDecimal newPrice, int newPlanDays,
                                          LocalDateTime now) {
        if (subscription.getStatus() != SubscriptionStatus.ACTIVE || subscription.getPaidPeriod() == null
                || newPrice.signum() <= 0) {
            return Optional.empty();
        }
        BigDecimal value = subscription.getPaidPeriod().remainingValue(now);
        if (value.signum() <= 0) return Optional.empty();

        long seconds = value.multiply(BigDecimal.valueOf(newPlanDays * SECONDS_PER_DAY))
                .divide(newPrice, 0, RoundingMode.CEILING).longValueExact();
        LocalDateTime paidUntil = now.plusSeconds(seconds);
        LocalDateTime midnight = paidUntil.truncatedTo(ChronoUnit.DAYS);
        return Optional.of(new PlanCredit(value, paidUntil,
                midnight.isBefore(paidUntil) ? midnight.plusDays(1) : midnight));
    }

    /** When the new recurring charge has to start. */
    public LocalDateTime firstChargeAt(LocalDateTime now) {
        LocalDateTime limit = now.plusDays(MAX_DEFERRAL_DAYS);
        return accessUntil.isAfter(limit) ? limit : accessUntil;
    }

    /** Days of access from now, counting a started day as a whole one. */
    public long days(LocalDateTime now) {
        return (Duration.between(now, accessUntil).getSeconds() + SECONDS_PER_DAY - 1) / SECONDS_PER_DAY;
    }
}
