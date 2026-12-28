package com.saudefacil.application.port.in.systemfee;

import com.saudefacil.api.dto.fees.FeeCalculationResponseDTO;
import com.saudefacil.api.dto.fees.FeeConfigDTO;
import com.saudefacil.domain.enums.PaymentMethod;

import java.math.BigDecimal;

public interface CalculateFeesUseCase {

    FeeConfigDTO getConfig(String userId);

    FeeCalculationResponseDTO calculate(BigDecimal amount, PaymentMethod paymentMethod,
                                        boolean professionalAbsorbsFees, String userId);
}
