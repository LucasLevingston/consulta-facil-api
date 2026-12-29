package com.saudefacil.application.service.wallet;

import com.saudefacil.application.port.in.wallet.CreditWalletFromCommissionUseCase;
import com.saudefacil.application.port.in.wallet.GetOrCreateWalletUseCase;
import com.saudefacil.domain.entity.Wallet;
import com.saudefacil.domain.entity.WalletTransaction;
import com.saudefacil.domain.enums.WalletTransactionType;
import com.saudefacil.domain.port.out.wallet.WalletRepositoryPort;
import com.saudefacil.domain.port.out.wallet.WalletTransactionRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class CreditWalletFromCommissionService implements CreditWalletFromCommissionUseCase {

    private final GetOrCreateWalletUseCase getOrCreateWalletUseCase;
    private final WalletRepositoryPort walletRepository;
    private final WalletTransactionRepositoryPort walletTransactionRepository;

    @Override
    @Transactional
    public void execute(String userId, BigDecimal amount, String commissionId) {
        Wallet wallet = getOrCreateWalletUseCase.execute(userId);
        wallet.credit(amount);
        walletRepository.save(wallet);
        walletTransactionRepository.save(WalletTransaction.builder()
                .walletId(wallet.getId())
                .type(WalletTransactionType.REFERRAL_COMMISSION)
                .amount(amount)
                .description("Comissão de indicação liberada")
                .referenceId(commissionId)
                .referenceType("REFERRAL_COMMISSION")
                .build());
    }
}
