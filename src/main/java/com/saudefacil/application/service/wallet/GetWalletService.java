package com.saudefacil.application.service.wallet;

import com.saudefacil.api.dto.billing.wallet.WalletDTO;
import com.saudefacil.application.port.in.wallet.GetWalletUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Wallet;
import com.saudefacil.domain.port.out.wallet.WalletRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetWalletService implements GetWalletUseCase {

    private final WalletRepositoryPort walletRepository;
    private final WalletMapper walletMapper;

    @Override
    @Transactional(readOnly = true)
    public WalletDTO execute(String userId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", userId));
        return walletMapper.toDTO(wallet);
    }
}
