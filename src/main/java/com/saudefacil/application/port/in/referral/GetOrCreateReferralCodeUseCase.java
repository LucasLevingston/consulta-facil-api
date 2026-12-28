package com.saudefacil.application.port.in.referral;

import com.saudefacil.api.dto.billing.referral.ReferralCodeDTO;

public interface GetOrCreateReferralCodeUseCase {

    ReferralCodeDTO execute(String userId);
}
