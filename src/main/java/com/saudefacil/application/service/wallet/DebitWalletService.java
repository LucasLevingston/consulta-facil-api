package com.saudefacil.application.service.wallet;

import com.saudefacil.application.port.in.wallet.DebitWalletUseCase;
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
public class DebitWalletService implements DebitWalletUseCase {

    private final GetOrCreateWalletUseCase getOrCreateWalletUseCase;
    private final WalletRepositoryPort walletRepository;
    private final WalletTransactionRepositoryPort walletTransactionRepository;

    @Override
    @Transactional
    public void execute(String userId, BigDecimal amount, String description) {
        Wallet wallet = getOrCreateWalletUseCase.execute(userId);
        wallet.debit(amount);
        walletRepository.save(wallet);
        walletTransactionRepository.save(WalletTransaction.builder()
                .walletId(wallet.getId())
                .type(WalletTransactionType.WITHDRAW)
                .amount(amount)
                .description(description)
                .build());
    }
}
