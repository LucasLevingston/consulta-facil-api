package com.saudefacil.application.service.commission;

import com.saudefacil.application.port.in.commission.CancelCommissionUseCase;
import com.saudefacil.application.port.in.wallet.ReleasePendingWalletCommissionUseCase;
import com.saudefacil.domain.enums.CommissionStatus;
import com.saudefacil.domain.port.out.referral.ReferralCommissionRepositoryPort;
import com.saudefacil.domain.port.out.referral.ReferralRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CancelCommissionService implements CancelCommissionUseCase {

    private final ReferralCommissionRepositoryPort commissionRepository;
    private final ReferralRepositoryPort referralRepository;
    private final ReleasePendingWalletCommissionUseCase releasePendingWalletCommissionUseCase;

    @Override
    @Transactional
    public void execute(String paymentId) {
        commissionRepository.findByPaymentId(paymentId).ifPresent(commission -> {
            if (commission.getStatus() == CommissionStatus.CANCELED) return;

            if (commission.getStatus() == CommissionStatus.PENDING) {
                referralRepository.findById(commission.getReferralId()).ifPresent(referral ->
                        releasePendingWalletCommissionUseCase.execute(referral.getReferrerId(), commission.getAmount()));
            }

            commission.setStatus(CommissionStatus.CANCELED);
            commissionRepository.save(commission);
        });
    }
}
