package com.saudefacil.application.service.referral;

import com.saudefacil.api.dto.billing.referral.ReferralDTO;
import com.saudefacil.domain.entity.Referral;
import org.springframework.stereotype.Component;

@Component
public class ReferralMapper {

    public ReferralDTO toDTO(Referral r) {
        return ReferralDTO.builder()
                .id(r.getId())
                .referrerId(r.getReferrerId())
                .referredId(r.getReferredId())
                .referralCodeId(r.getReferralCodeId())
                .firstPaymentId(r.getFirstPaymentId())
                .status(r.getStatus())
                .createdAt(r.getCreatedAt())
                .build();
    }
}
