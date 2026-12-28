package com.consultafacil.application.port.in.auth;

public interface LogoutUseCase {

    /** Ends the session of the access token and its renewal: the given refresh token, or all of the user's. */
    void execute(String bearerToken, String refreshToken);
}
