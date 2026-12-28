package com.saudefacil.application.port.in.referral;

import com.saudefacil.api.dto.billing.referral.ReferralDTO;

import java.util.List;

public interface GetAllReferralsUseCase {

    List<ReferralDTO> execute();
}
