package com.saudefacil.application.port.in.wallet;

import java.math.BigDecimal;

public interface AddPendingWalletCommissionUseCase {
    void execute(String userId, BigDecimal amount, String commissionId);
}
