package com.saudefacil.application.service.coupon;

import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.Coupon;
import com.saudefacil.domain.entity.CouponUse;
import com.saudefacil.domain.port.out.coupon.CouponRepositoryPort;
import com.saudefacil.domain.port.out.coupon.CouponUseRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecordCouponUseServiceTest {

    @Mock CouponRepositoryPort couponRepository;
    @Mock CouponUseRepositoryPort couponUseRepository;

    @InjectMocks RecordCouponUseService service;

    private Coupon coupon() {
        return Coupon.builder().id("c-1").code("PROMO10").maxUsesPerUser(1).build();
    }

    @Test
    void execute_couponFound_incrementsAndSavesUse() {
        when(couponRepository.findByIdForUpdate("c-1")).thenReturn(Optional.of(coupon()));
        when(couponUseRepository.countByUserIdAndCouponId("u-1", "c-1")).thenReturn(0L);
        when(couponRepository.incrementCurrentUses("c-1")).thenReturn(1);

        service.execute("c-1", "u-1", "sub-1", new BigDecimal("10.00"));

        verify(couponUseRepository).save(any(CouponUse.class));
    }

    @Test
    void execute_couponNotFound_doesNothing() {
        when(couponRepository.findByIdForUpdate("bad")).thenReturn(Optional.empty());

        service.execute("bad", "u-1", "sub-1", BigDecimal.TEN);

        verify(couponUseRepository, never()).save(any());
    }

    @Test
    void execute_globalLimitTakenByAnotherRequest_throwsAndRecordsNothing() {
        when(couponRepository.findByIdForUpdate("c-1")).thenReturn(Optional.of(coupon()));
        when(couponUseRepository.countByUserIdAndCouponId("u-1", "c-1")).thenReturn(0L);
        when(couponRepository.incrementCurrentUses("c-1")).thenReturn(0);

        assertThatThrownBy(() -> service.execute("c-1", "u-1", "sub-2", BigDecimal.TEN))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Cupom esgotado");
        verify(couponUseRepository, never()).save(any());
    }

    @Test
    void execute_userAlreadyUsedCoupon_throwsWithoutIncrementing() {
        when(couponRepository.findByIdForUpdate("c-1")).thenReturn(Optional.of(coupon()));
        when(couponUseRepository.countByUserIdAndCouponId("u-1", "c-1")).thenReturn(1L);

        assertThatThrownBy(() -> service.execute("c-1", "u-1", "sub-2", BigDecimal.TEN))
                .isInstanceOf(BadRequestException.class);
        verify(couponRepository, never()).incrementCurrentUses(any());
        verify(couponUseRepository, never()).save(any());
    }

    @Test
    void execute_sameSubscriptionRetried_recordsNothingNew() {
        CouponUse existing = CouponUse.builder().coupon(coupon()).userId("u-1").subscriptionId("sub-1").build();
        when(couponRepository.findByIdForUpdate("c-1")).thenReturn(Optional.of(coupon()));
        when(couponUseRepository.findByCouponId("c-1")).thenReturn(List.of(existing));

        service.execute("c-1", "u-1", "sub-1", BigDecimal.TEN);

        verify(couponRepository, never()).incrementCurrentUses(any());
        verify(couponUseRepository, never()).save(any());
    }
}
