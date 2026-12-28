package com.saudefacil.application.port.in.subscription;

public interface HandlePreapprovalWebhookUseCase {
    void execute(String preapprovalId);
}
