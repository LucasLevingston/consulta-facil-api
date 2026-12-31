package com.saudefacil.application.service.coupon;

import com.saudefacil.api.dto.billing.coupon.CouponUsageResponseDTO;
import com.saudefacil.api.dto.billing.coupon.CouponValidationResultDTO;
import com.saudefacil.application.port.in.coupon.ValidateCouponUsageUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.Coupon;
import com.saudefacil.domain.entity.CouponUsage;
import com.saudefacil.domain.enums.CouponStatus;
import com.saudefacil.domain.enums.CouponType;
import com.saudefacil.domain.port.out.coupon.CouponRepositoryPort;
import com.saudefacil.domain.port.out.coupon.CouponUsageRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplyCouponServiceTest {

    @Mock CouponRepositoryPort couponRepository;
    @Mock CouponUsageRepositoryPort couponUsageRepository;
    @Mock ValidateCouponUsageUseCase validateCouponUsageUseCase;

    ApplyCouponService service;
    CouponUsageMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new CouponUsageMapper();
        service = new ApplyCouponService(couponRepository, couponUsageRepository, validateCouponUsageUseCase, mapper);
    }

    private Coupon activeCoupon() {
        return Coupon.builder()
                .id("c-1").code("SAVE10").description("10% off")
                .type(CouponType.PERCENT).value(new BigDecimal("10.00"))
                .status(CouponStatus.ACTIVE).currentUses(0).maxUsesPerUser(1)
                .build();
    }

    @Test
    void execute_validCoupon_returnsCouponUsageResponseDTO() {
        Coupon coupon = activeCoupon();
        CouponValidationResultDTO validation = CouponValidationResultDTO.valid(
                new BigDecimal("14.99"), new BigDecimal("134.91"), "SAVE10");
        when(validateCouponUsageUseCase.execute("SAVE10", "u-1", new BigDecimal("149.90")))
                .thenReturn(validation);
        when(couponRepository.findByCodeIgnoreCaseForUpdate("SAVE10")).thenReturn(Optional.of(coupon));
        CouponUsage saved = CouponUsage.builder()
                .id("usage-1").coupon(coupon).userId("u-1")
                .paymentId("pay-1").discountAmount(new BigDecimal("14.99")).build();
        when(couponUsageRepository.save(any(CouponUsage.class))).thenReturn(saved);
        when(couponRepository.incrementCurrentUses("c-1")).thenReturn(1);

        CouponUsageResponseDTO result = service.execute("SAVE10", "u-1", "pay-1", new BigDecimal("149.90"));

        assertThat(result.getId()).isEqualTo("usage-1");
        assertThat(result.getCouponId()).isEqualTo("c-1");
        assertThat(result.getCouponCode()).isEqualTo("SAVE10");
        assertThat(result.getUserId()).isEqualTo("u-1");
        assertThat(result.getDiscountAmount()).isEqualByComparingTo("14.99");
        verify(couponRepository).incrementCurrentUses("c-1");
        verify(couponUsageRepository).save(any(CouponUsage.class));
    }

    @Test
    void execute_invalidValidationResult_throwsBadRequestAndRecordsNothing() {
        CouponValidationResultDTO invalid = CouponValidationResultDTO.invalid("Cupom expirado");
        when(couponRepository.findByCodeIgnoreCaseForUpdate("SAVE10")).thenReturn(Optional.of(activeCoupon()));
        when(validateCouponUsageUseCase.execute("SAVE10", "u-1", new BigDecimal("100.00")))
                .thenReturn(invalid);

        assertThatThrownBy(() -> service.execute("SAVE10", "u-1", "pay-1", new BigDecimal("100.00")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cupom inválido: Cupom expirado");

        verify(couponRepository, never()).incrementCurrentUses(anyString());
        verify(couponUsageRepository, never()).save(any());
    }

    @Test
    void execute_unknownCode_throwsBadRequestBeforeValidation() {
        when(couponRepository.findByCodeIgnoreCaseForUpdate("GHOST")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("GHOST", "u-1", "pay-1", new BigDecimal("100.00")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cupom inválido");

        verify(validateCouponUsageUseCase, never()).execute(anyString(), anyString(), any(BigDecimal.class));
        verify(couponUsageRepository, never()).save(any());
    }

    @Test
    void execute_locksCouponRowBeforeValidatingPerUserUsage() {
        when(couponRepository.findByCodeIgnoreCaseForUpdate("SAVE10")).thenReturn(Optional.of(activeCoupon()));
        when(validateCouponUsageUseCase.execute("SAVE10", "u-1", new BigDecimal("100.00")))
                .thenReturn(CouponValidationResultDTO.valid(new BigDecimal("10.00"), new BigDecimal("90.00"), "SAVE10"));
        when(couponUsageRepository.save(any(CouponUsage.class)))
                .thenReturn(CouponUsage.builder().id("usage-2").coupon(activeCoupon()).userId("u-1").build());
        when(couponRepository.incrementCurrentUses("c-1")).thenReturn(1);

        service.execute("SAVE10", "u-1", "pay-1", new BigDecimal("100.00"));

        InOrder inOrder = inOrder(couponRepository, validateCouponUsageUseCase);
        inOrder.verify(couponRepository).findByCodeIgnoreCaseForUpdate("SAVE10");
        inOrder.verify(validateCouponUsageUseCase).execute("SAVE10", "u-1", new BigDecimal("100.00"));
    }

    @Test
    void execute_lastUseTakenByConcurrentRequest_rejectsAndRecordsNothing() {
        CouponValidationResultDTO validation = CouponValidationResultDTO.valid(
                new BigDecimal("14.99"), new BigDecimal("134.91"), "SAVE10");
        when(validateCouponUsageUseCase.execute("SAVE10", "u-1", new BigDecimal("149.90")))
                .thenReturn(validation);
        when(couponRepository.findByCodeIgnoreCaseForUpdate("SAVE10")).thenReturn(Optional.of(activeCoupon()));
        when(couponRepository.incrementCurrentUses("c-1")).thenReturn(0);

        assertThatThrownBy(() -> service.execute("SAVE10", "u-1", "pay-1", new BigDecimal("149.90")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cupom esgotado");

        verify(couponUsageRepository, never()).save(any());
    }
}
