package com.saudefacil.application.port.in.subscription;

public interface HandlePaymentApprovedUseCase {
    void execute(String paymentId);
}
