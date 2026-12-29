package com.saudefacil.application.port.in.auth;

public interface LogoutUseCase {

    void execute(String bearerToken);
}
