package com.saudefacil.application.service.wallet;

import com.saudefacil.api.dto.billing.wallet.WalletTransactionDTO;
import com.saudefacil.application.port.in.wallet.GetOrCreateWalletUseCase;
import com.saudefacil.application.port.in.wallet.GetWalletTransactionsUseCase;
import com.saudefacil.domain.entity.Wallet;
import com.saudefacil.domain.port.out.wallet.WalletTransactionRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GetWalletTransactionsService implements GetWalletTransactionsUseCase {

    private final GetOrCreateWalletUseCase getOrCreateWalletUseCase;
    private final WalletTransactionRepositoryPort walletTransactionRepository;
    private final WalletTransactionMapper walletTransactionMapper;

    @Override
    @Transactional(readOnly = true)
    public List<WalletTransactionDTO> execute(String userId) {
        Wallet wallet = getOrCreateWalletUseCase.execute(userId);
        return walletTransactionRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId()).stream()
                .map(walletTransactionMapper::toDTO)
                .collect(Collectors.toList());
    }
}
