package com.saudefacil.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

/** Money the subscriber paid and the time it pays for. A trial or a granted period has none. */
@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaidPeriod {

    @Column(name = "paid_value", precision = 19, scale = 8)
    private BigDecimal value;

    @Column(name = "paid_from")
    private LocalDateTime from;

    @Column(name = "paid_until")
    private LocalDateTime until;

    /** Part of the value not used yet, proportional to the time left. */
    public BigDecimal remainingValue(LocalDateTime now) {
        if (value == null || from == null || until == null
                || !until.isAfter(now) || !until.isAfter(from)) {
            return BigDecimal.ZERO;
        }
        return value.multiply(BigDecimal.valueOf(Duration.between(now, until).getSeconds()))
                .divide(BigDecimal.valueOf(Duration.between(from, until).getSeconds()), 8, RoundingMode.DOWN);
    }
}
