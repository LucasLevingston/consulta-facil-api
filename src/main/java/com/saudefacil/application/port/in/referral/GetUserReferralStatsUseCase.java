package com.saudefacil.application.port.in.referral;

import com.saudefacil.api.dto.billing.referral.ReferralStatsDTO;

public interface GetUserReferralStatsUseCase {

    ReferralStatsDTO execute(String userId);
}
