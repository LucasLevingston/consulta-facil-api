package com.saudefacil.application.port.in.wallet;

import com.saudefacil.api.dto.billing.wallet.WalletTransactionDTO;

import java.util.List;

public interface GetWalletTransactionsUseCase {
    List<WalletTransactionDTO> execute(String userId);
}
