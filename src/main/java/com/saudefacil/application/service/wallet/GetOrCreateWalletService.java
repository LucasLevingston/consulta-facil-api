package com.saudefacil.application.service.wallet;

import com.saudefacil.application.port.in.wallet.GetOrCreateWalletUseCase;
import com.saudefacil.domain.entity.Wallet;
import com.saudefacil.domain.port.out.wallet.WalletRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetOrCreateWalletService implements GetOrCreateWalletUseCase {

    private final WalletRepositoryPort walletRepository;

    @Override
    @Transactional
    public Wallet execute(String userId) {
        return walletRepository.findByUserId(userId).orElseGet(() -> {
            Wallet wallet = Wallet.builder().userId(userId).build();
            return walletRepository.save(wallet);
        });
    }
}
