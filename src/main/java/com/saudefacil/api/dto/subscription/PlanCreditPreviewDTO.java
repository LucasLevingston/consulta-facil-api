package com.saudefacil.api.dto.subscription;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** What the current plan leaves as credit for another one. No credit: zero value, zero days, no date. */
public record PlanCreditPreviewDTO(BigDecimal creditValue, long creditDays, LocalDateTime firstChargeAt) {
}
