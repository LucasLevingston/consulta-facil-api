package com.saudefacil.adapter.out.persistence.wallet;

import com.saudefacil.domain.entity.WalletTransaction;
import com.saudefacil.domain.port.out.wallet.WalletTransactionRepositoryPort;
import com.saudefacil.domain.repository.wallet.WalletTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class WalletTransactionRepositoryAdapter implements WalletTransactionRepositoryPort {

    private final WalletTransactionRepository walletTransactionRepository;

    @Override
    public WalletTransaction save(WalletTransaction transaction) {
        return walletTransactionRepository.save(transaction);
    }

    @Override
    public List<WalletTransaction> findByWalletIdOrderByCreatedAtDesc(String walletId) {
        return walletTransactionRepository.findByWalletIdOrderByCreatedAtDesc(walletId);
    }
}
