package com.saudefacil.application.port.in.auth;

public interface RequestMagicLinkUseCase {
    void execute(String email);
}
