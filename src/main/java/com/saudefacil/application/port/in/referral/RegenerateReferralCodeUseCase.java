package com.saudefacil.application.port.in.referral;

import com.saudefacil.api.dto.billing.referral.ReferralCodeDTO;

public interface RegenerateReferralCodeUseCase {

    ReferralCodeDTO execute(String userId);
}
