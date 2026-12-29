package com.saudefacil.application.port.in.wallet;

import com.saudefacil.api.dto.billing.wallet.WalletDTO;

import java.util.List;

public interface GetAllWalletsUseCase {
    List<WalletDTO> execute();
}
