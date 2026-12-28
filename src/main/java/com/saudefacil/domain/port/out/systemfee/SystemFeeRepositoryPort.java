package com.saudefacil.domain.port.out.systemfee;

import com.saudefacil.domain.entity.SystemFee;
import com.saudefacil.domain.enums.PaymentType;

import java.util.List;
import java.util.Optional;

public interface SystemFeeRepositoryPort {
    SystemFee save(SystemFee systemFee);
    Optional<SystemFee> findById(String id);
    Optional<SystemFee> findByPaymentType(PaymentType paymentType);
    List<SystemFee> findAll();
    List<SystemFee> findAllActive();
}
