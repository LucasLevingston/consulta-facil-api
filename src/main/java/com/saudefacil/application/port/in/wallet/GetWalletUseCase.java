package com.saudefacil.application.port.in.wallet;

import com.saudefacil.api.dto.billing.wallet.WalletDTO;

public interface GetWalletUseCase {
    WalletDTO execute(String userId);
}
