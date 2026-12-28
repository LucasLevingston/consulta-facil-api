package com.saudefacil.application.port.in.wallet;

import com.saudefacil.domain.entity.Wallet;

public interface GetOrCreateWalletUseCase {
    Wallet execute(String userId);
}
