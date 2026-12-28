package com.saudefacil.application.port.in.auth;

public interface ResetPasswordUseCase {

    void execute(String rawToken, String newPassword);
}
