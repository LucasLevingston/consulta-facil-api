package com.saudefacil.application.service.systemfee;

import com.saudefacil.api.dto.billing.systemfee.SystemFeeResponseDTO;
import com.saudefacil.domain.entity.SystemFee;
import org.springframework.stereotype.Component;

@Component
public class SystemFeeMapper {

    public SystemFeeResponseDTO toDTO(SystemFee f) {
        return SystemFeeResponseDTO.builder()
                .id(f.getId())
                .paymentType(f.getPaymentType())
                .fixedFee(f.getFixedFee())
                .percentageFee(f.getPercentageFee())
                .active(f.isActive())
                .updatedAt(f.getUpdatedAt())
                .build();
    }
}
