package com.saudefacil.application.port.in.auth;

public interface GoogleOAuthRedirectUseCase {
    String buildAuthorizationUrl(String state);
}
