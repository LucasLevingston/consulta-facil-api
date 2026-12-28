package com.saudefacil.application.service.wallet;

import com.saudefacil.application.port.in.wallet.GetOrCreateWalletUseCase;
import com.saudefacil.application.port.in.wallet.ReleasePendingWalletCommissionUseCase;
import com.saudefacil.domain.entity.Wallet;
import com.saudefacil.domain.port.out.wallet.WalletRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class ReleasePendingWalletCommissionService implements ReleasePendingWalletCommissionUseCase {

    private final GetOrCreateWalletUseCase getOrCreateWalletUseCase;
    private final WalletRepositoryPort walletRepository;

    @Override
    @Transactional
    public void execute(String userId, BigDecimal amount) {
        Wallet wallet = getOrCreateWalletUseCase.execute(userId);
        wallet.releasePending(amount);
        walletRepository.save(wallet);
    }
}
