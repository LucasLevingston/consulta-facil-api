package com.saudefacil.application.service.coupon;

import com.saudefacil.api.dto.billing.coupon.CouponValidationResultDTO;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Coupon;
import com.saudefacil.domain.enums.CouponStatus;
import com.saudefacil.domain.enums.CouponType;
import com.saudefacil.domain.port.out.coupon.CouponRepositoryPort;
import com.saudefacil.domain.port.out.coupon.CouponUsageRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ValidateCouponUsageServiceTest {

    @Mock CouponRepositoryPort couponRepository;
    @Mock CouponUsageRepositoryPort couponUsageRepository;

    /** Business wall clock: 2026-12-30 09:00 in Fortaleza (12:00 UTC). */
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-30T12:00:00Z"), ZoneId.of("America/Fortaleza"));
    private final LocalDateTime businessNow = LocalDateTime.now(clock);

    ValidateCouponUsageService service;

    @BeforeEach
    void setUp() {
        service = new ValidateCouponUsageService(couponRepository, couponUsageRepository, clock);
    }

    private Coupon activeCoupon() {
        return Coupon.builder()
                .id("c-1").code("SAVE10").description("10% off")
                .type(CouponType.PERCENT).value(new BigDecimal("10.00"))
                .status(CouponStatus.ACTIVE).currentUses(0)
                .maxUsesPerUser(1)
                .build();
    }

    @Test
    void execute_couponNotFound_returnsInvalidResult() {
        when(couponRepository.findByCodeIgnoreCase("GHOST")).thenReturn(Optional.empty());

        CouponValidationResultDTO result = service.execute("GHOST", "u-1", new BigDecimal("100.00"));

        assertThat(result.isValid()).isFalse();
        assertThat(result.getMessage()).isEqualTo("Cupom inválido");
    }

    @Test
    void execute_inactiveCoupon_returnsInvalidResult() {
        Coupon coupon = activeCoupon();
        coupon.setStatus(CouponStatus.INACTIVE);
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));

        CouponValidationResultDTO result = service.execute("SAVE10", "u-1", new BigDecimal("100.00"));

        assertThat(result.isValid()).isFalse();
        assertThat(result.getMessage()).contains("inativo");
    }

    @Test
    void execute_couponNotYetActive_returnsInvalidResult() {
        Coupon coupon = activeCoupon();
        coupon.setStartsAt(LocalDateTime.now(clock).plusDays(1));
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));

        CouponValidationResultDTO result = service.execute("SAVE10", "u-1", new BigDecimal("100.00"));

        assertThat(result.isValid()).isFalse();
        assertThat(result.getMessage()).contains("não está ativo");
    }

    @Test
    void execute_expiredCoupon_returnsInvalidResult() {
        Coupon coupon = activeCoupon();
        coupon.setExpiresAt(LocalDateTime.now(clock).minusDays(1));
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));

        CouponValidationResultDTO result = service.execute("SAVE10", "u-1", new BigDecimal("100.00"));

        assertThat(result.isValid()).isFalse();
        assertThat(result.getMessage()).contains("expirado");
    }

    @Test
    void execute_maxUsesReached_returnsInvalidResult() {
        Coupon coupon = activeCoupon();
        coupon.setMaxUses(5);
        coupon.setCurrentUses(5);
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));

        CouponValidationResultDTO result = service.execute("SAVE10", "u-1", new BigDecimal("100.00"));

        assertThat(result.isValid()).isFalse();
        assertThat(result.getMessage()).contains("esgotado");
    }

    @Test
    void execute_percentDiscount_calculatesCorrectly() {
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(activeCoupon()));

        CouponValidationResultDTO result = service.execute("SAVE10", "u-1", new BigDecimal("149.90"));

        assertThat(result.isValid()).isTrue();
        assertThat(result.getDiscountAmount()).isEqualByComparingTo("14.99");
        assertThat(result.getFinalAmount()).isEqualByComparingTo("134.91");
        assertThat(result.getCouponCode()).isEqualTo("SAVE10");
    }

    @Test
    void execute_fixedDiscount_calculatesCorrectly() {
        Coupon coupon = activeCoupon();
        coupon.setType(CouponType.FIXED);
        coupon.setValue(new BigDecimal("30.00"));
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));

        CouponValidationResultDTO result = service.execute("SAVE10", "u-1", new BigDecimal("149.90"));

        assertThat(result.isValid()).isTrue();
        assertThat(result.getDiscountAmount()).isEqualByComparingTo("30.00");
        assertThat(result.getFinalAmount()).isEqualByComparingTo("119.90");
    }

    @Test
    void execute_fixedDiscountExceedsAmount_capsAtAmount() {
        Coupon coupon = activeCoupon();
        coupon.setType(CouponType.FIXED);
        coupon.setValue(new BigDecimal("200.00"));
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));

        CouponValidationResultDTO result = service.execute("SAVE10", "u-1", new BigDecimal("149.90"));

        assertThat(result.isValid()).isTrue();
        assertThat(result.getDiscountAmount()).isEqualByComparingTo("149.90");
        assertThat(result.getFinalAmount()).isEqualByComparingTo("0.00");
    }

    @Test
    void execute_couponWithFutureStartsAt_returnsInvalidResult() {
        Coupon coupon = activeCoupon();
        coupon.setStartsAt(LocalDateTime.now(clock).plusHours(1));
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));

        CouponValidationResultDTO result = service.execute("SAVE10", "u-1", new BigDecimal("100.00"));

        assertThat(result.isValid()).isFalse();
    }

    @Test
    void execute_maxUsesNullAndCurrentUsesHigh_returnsValid() {
        Coupon coupon = activeCoupon();
        coupon.setMaxUses(null);
        coupon.setCurrentUses(9999);
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));

        CouponValidationResultDTO result = service.execute("SAVE10", "u-1", new BigDecimal("100.00"));

        assertThat(result.isValid()).isTrue();
    }

    @Test
    void execute_userAlreadyReachedPerUserLimit_returnsInvalidResult() {
        Coupon coupon = activeCoupon();
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));
        when(couponUsageRepository.countByUserIdAndCouponId("u-1", "c-1")).thenReturn(1L);

        CouponValidationResultDTO result = service.execute("SAVE10", "u-1", new BigDecimal("100.00"));

        assertThat(result.isValid()).isFalse();
        assertThat(result.getMessage()).contains("número máximo");
    }

    @Test
    void execute_userBelowPerUserLimit_returnsValidResult() {
        Coupon coupon = activeCoupon();
        coupon.setMaxUsesPerUser(2);
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));
        when(couponUsageRepository.countByUserIdAndCouponId("u-1", "c-1")).thenReturn(1L);

        CouponValidationResultDTO result = service.execute("SAVE10", "u-1", new BigDecimal("100.00"));

        assertThat(result.isValid()).isTrue();
    }

    @Test
    void execute_couponStartingLaterTodayInBusinessTime_returnsInvalidResult() {
        Coupon coupon = activeCoupon();
        coupon.setStartsAt(businessNow.plusMinutes(1));
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));

        CouponValidationResultDTO result = service.execute("SAVE10", "u-1", new BigDecimal("100.00"));

        assertThat(result.isValid()).isFalse();
        assertThat(result.getMessage()).contains("não está ativo");
    }

    @Test
    void execute_couponEndingAtBusinessTimeNotYetPassed_returnsValidResult() {
        Coupon coupon = activeCoupon();
        coupon.setStartsAt(businessNow.minusDays(1));
        coupon.setExpiresAt(businessNow.plusMinutes(1));
        when(couponRepository.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(coupon));

        CouponValidationResultDTO result = service.execute("SAVE10", "u-1", new BigDecimal("100.00"));

        assertThat(result.isValid()).isTrue();
    }
}
