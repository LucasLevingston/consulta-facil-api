package com.saudefacil.domain.port.out.wallet;

import com.saudefacil.domain.entity.WalletTransaction;

import java.util.List;

public interface WalletTransactionRepositoryPort {
    WalletTransaction save(WalletTransaction transaction);
    List<WalletTransaction> findByWalletIdOrderByCreatedAtDesc(String walletId);
}
